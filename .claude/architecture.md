# Architecture

## Service Topology

Four Spring Boot 3.3.11 (Java 21) microservices, each with its own MySQL database:

| Service | Port | DB Port | Database | Key Dependencies |
|---------|------|---------|----------|-----------------|
| user-service | 8081 | 3306 | user_db | Spring Security, Redis Session |
| concert-service | 8082 | 3308 | concert_db | Kafka Consumer, Redis (분산 락) |
| order-service | 8083 | 3309 | order_db | Kafka Consumer, QueryDSL, RestClient |
| payment-service | 8084 | 3310 | payment_db | Kafka Producer/Consumer, OpenFeign |

## Inter-Service Communication

### Synchronous (HTTP)

| Caller | Callee | Client Type | Class | Endpoints Called |
|--------|--------|-------------|-------|-----------------|
| order-service | concert-service | RestClient | `ConcertServiceClient` | `PATCH /api/seats/{seatId}/hold`, `PATCH /api/seats/{seatId}/release` |
| payment-service | order-service | OpenFeign | `OrderServiceClient` | `GET /api/internal/orders/{orderId}`, `PATCH /api/internal/orders/{orderId}/refund-request`, `PATCH /api/internal/orders/{orderId}/refunded` |
| payment-service | Toss Payments | OpenFeign | `TossPaymentsClient` | `POST /v1/payments/confirm`, `POST /v1/payments/{paymentKey}/cancel` |

**RestClient vs OpenFeign 선택 기준**: order-service는 Spring 6 기본 RestClient 사용, payment-service는 Spring Cloud OpenFeign 사용 (BOM `spring-cloud-dependencies:2023.0.5` 필요).

### Asynchronous (Kafka)

| Topic | Producer | Consumers | Purpose |
|-------|----------|-----------|---------|
| `payment-completed` | payment-service | concert-service (→ seat SOLD), order-service (→ order COMPLETED, reservation ORDERED) | 결제 완료 이벤트 |
| `payment-refunded` | payment-service | concert-service (→ seat AVAILABLE 복원) | 환불 완료 이벤트 |
| `payment-result` | payment-service | payment-service (→ Payment 상태 업데이트) | 결제 결과 내부 처리 |

- Kafka 직렬화: String (JSON 수동 직렬화/역직렬화)
- AckMode: `MANUAL_IMMEDIATE` (수동 커밋)
- Auto Offset Reset: `earliest`
- 모든 Kafka 리스너는 `@Transactional`로 DB 작업과 원자성 보장

## Core Flow: 예약 → 주문 → 결제

```
1. POST /api/reservations/hold (order-service)
   → ConcertServiceClient.holdSeat() → concert-service에서 좌석 TEMPORARILY_HELD
   → Redis TTL 키 설정 (5분, reservation.hold-minutes)

2. POST /api/orders (order-service)
   → 예약 기반 주문 생성 (PENDING_PAYMENT)

3. POST /api/payments/prepare/{orderId} (payment-service)
   → OrderServiceClient로 주문 검증
   → orderNumber 생성 (O{orderId}{UUID8})

4. POST /api/payments/confirm (payment-service)
   → TossPaymentsClient.confirmPayment() 호출
   → 성공 시 Kafka payment-completed 발행

5. Kafka 소비:
   - concert-service: 좌석 → SOLD
   - order-service: 주문 → COMPLETED, 예약 → ORDERED
   - payment-service: Payment → COMPLETED (payment-result 토픽)
```

## Concurrency Control

좌석 점유 시 2층 방어 전략:

1. **Redis 분산 락**: `seat:lock:{seatId}` 키, TTL 5초. `setIfAbsent()`로 원자적 획득.
2. **DB 비관적 락**: `@Lock(LockModeType.PESSIMISTIC_WRITE)` — `SeatRepository.findByIdForUpdate()`, `OrderRepository.findByIdForUpdate()`

낙관적 락(@Version)은 사용하지 않음.

## State Transitions

### SeatStatus (concert-service)
```
AVAILABLE → TEMPORARILY_HELD → SOLD
TEMPORARILY_HELD → AVAILABLE (만료/취소 시)
SOLD → AVAILABLE (환불 시)
```

### ReservationStatus (order-service)
```
HOLDING → ORDERED (결제 완료)
HOLDING → EXPIRED (TTL 만료)
HOLDING → CANCELLED (사용자 취소)
```

### OrderStatus (order-service)
```
PENDING_PAYMENT → COMPLETED (결제 완료 이벤트)
```

### OrderItemStatus (order-service)
```
ORDERED → CANCEL_REQUESTED → CANCELLED
ORDERED → CANCEL_REQUESTED → REFUND_REQUESTED → REFUNDED
```

### PaymentStatus (payment-service)
```
PENDING → COMPLETED (Toss 승인 성공)
PENDING → FAILED (Toss 승인 실패)
COMPLETED → PARTIALLY_REFUNDED (부분 환불)
COMPLETED → REFUNDED (전액 환불)
```

### RefundStatus (payment-service)
```
REQUESTED → APPROVED → COMPLETED
REQUESTED → REJECTED
APPROVED → FAILED
```

## Reservation Expiration

이중 만료 메커니즘:

1. **Redis Keyspace Notification (Primary)**: Redis `--notify-keyspace-events Ex` 설정. `ReservationExpireListener`가 `__keyevent@0__:expired` 패턴을 구독하여 만료 키 감지 → `ReservationService.expireReservation()` 호출 → 좌석 릴리스.

2. **@Scheduled Backup**: `ReservationExpireScheduler`가 30초 간격(`expire-schedule-rate`)으로 만료된 예약을 스캔하여 처리. Redis 이벤트 누락에 대한 백업.

- Redis TTL 키 형식: `reservation:expire:{reservationId}`
- 기본 만료 시간: 5분 (`reservation.hold-minutes`)

## Infrastructure

| Component | Port | Notes |
|-----------|------|-------|
| MySQL x4 | 3306, 3308, 3309, 3310 | 서비스별 독립 DB, 스키마: `docker/init-{service}/01_init.sql` |
| Redis | 6380 (외부) / 6379 (내부) | 세션, 분산 락, 예약 만료 TTL |
| Kafka | 9092 (외부) / 29092 (내부) | KRaft 모드 (Zookeeper 없음) |
| Prometheus | 9090 | `/actuator/prometheus` 스크래핑 |
| Grafana | 3000 | admin/admin |