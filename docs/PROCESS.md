# 프로세스 흐름 및 동시성 제어

## 예약 → 결제 프로세스 흐름

### 정상 플로우 (좌석 선택 → 예약 → 주문 → 결제)

```mermaid
sequenceDiagram
    actor User as 사용자
    participant Client as 클라이언트
    participant Order as order-service
    participant Redis as Redis
    participant Concert as concert-service
    participant Payment as payment-service
    participant Toss as 토스페이먼츠
    participant Kafka as Kafka

    Note over User, Kafka: 1단계 - 좌석 선택 (임시 선점 + 예약 생성)
    User->>Order: POST /api/reservations (A1, A2 좌석 선택)
    Order->>Redis: 분산 락 획득 (seat:A1, seat:A2)
    Redis-->>Order: 락 획득 성공
    Order->>Concert: RestClient - 좌석 임시 선점
    Concert->>Concert: Seats A1: AVAILABLE → TEMPORARILY_HELD
    Concert->>Concert: Seats A2: AVAILABLE → TEMPORARILY_HELD
    Concert-->>Order: 선점 성공
    Order->>Order: Reservations 생성 (HOLDING, 만료: 5분)
    Order->>Order: ReservationSeats 생성 (A1: 10만원, A2: 10만원)
    Order->>Redis: 분산 락 해제
    Order->>Redis: TTL 키 등록 (5분)
    Order-->>User: 예약 완료 응답

    Note over User, Kafka: 2단계 - 주문 생성
    User->>Order: POST /api/orders
    Order->>Order: Reservations 유효성 확인 (HOLDING, 만료 이내)
    Order->>Order: Orders 생성 (PENDING_PAYMENT, 총 20만원)
    Order->>Order: OrderItems 생성 (A1: 10만원, A2: 10만원)
    Order-->>User: 주문 정보 반환 (orderId, amount)

    Note over User, Kafka: 3단계 - 결제 준비
    User->>Client: 결제하기 클릭
    Client->>Payment: POST /api/payments/prepare/{orderId}
    Payment->>Order: OpenFeign - 주문 존재 여부 + 중복 결제 검증
    Payment->>Payment: 주문번호 채번 (O{orderId}{UUID 8자리})
    Payment-->>Client: { orderId, orderNumber, amount } 반환

    Note over User, Kafka: 4단계 - 결제 승인
    Client->>Toss: 결제창 호출 (orderNumber 전달)
    Toss-->>Client: 결제 인증 완료 (paymentKey 발급)
    Client->>Payment: POST /api/payments/confirm { paymentKey, orderNumber, orderId, amount }
    Payment->>Payment: 중복 결제 검증 (DB - orderId 기준)
    Payment->>Order: OpenFeign - 주문 조회 + 금액 검증
    Order-->>Payment: 주문 정보 반환 (totalAmount, seatIds)
    Payment->>Payment: Payments 생성 (PENDING 상태, orderNumber + paymentKey 저장)
    Payment->>Toss: OpenFeign - POST /v1/payments/confirm (body: paymentKey, orderId=orderNumber, amount)
    Toss-->>Payment: 승인 완료
    Payment->>Kafka: "payment-result" 이벤트 발행 (PAYMENT_COMPLETED)
    Payment->>Kafka: "payment-completed" 이벤트 발행
    Payment-->>Client: 결제 완료 응답

    Kafka-->>Payment: payment-result 이벤트 수신
    Payment->>Payment: Payments PENDING -> COMPLETED (method 저장)

    Kafka-->>Order: payment-completed 이벤트 수신
    Order->>Order: Orders -> COMPLETED
    Order->>Order: Reservations -> ORDERED

    Kafka-->>Concert: payment-completed 이벤트 수신
    Concert->>Concert: Seats A1, A2 -> SOLD
```

### 결제 만료 시나리오 (토스 웹훅 - EXPIRED/ABORTED)

```mermaid
sequenceDiagram
    participant Toss as 토스페이먼츠
    participant Payment as payment-service

    Note over Toss, Payment: 토스 결제창에서 10분 경과 또는 사용자 이탈
    Toss->>Payment: POST /api/webhook/toss
    Note right of Toss: { eventType: "PAYMENT_STATUS_CHANGED",<br/>data: { status: "EXPIRED", orderId, paymentKey } }
    Payment->>Payment: Payment 조회 (orderNumber 기준)
    Payment->>Payment: PENDING -> FAILED 상태 변경
    Payment-->>Toss: HTTP 200 OK
    Note over Toss, Payment: 토스가 만료 상태를 관리하므로 별도 TTL 불필요
```

### 토스 승인 실패 시나리오 (결제 승인 중 오류 발생)

```mermaid
sequenceDiagram
    actor User as 사용자
    participant Client as 클라이언트
    participant Payment as payment-service
    participant Toss as 토스페이먼츠
    participant Kafka as Kafka

    Client->>Payment: POST /api/payments/confirm { paymentKey, orderNumber, orderId, amount }
    Payment->>Payment: 중복 결제 검증 (DB) -> 통과
    Payment->>Payment: 주문 조회 + 금액 검증 -> 통과
    Payment->>Payment: Payments 생성 (PENDING 상태, orderNumber + paymentKey 저장)
    Payment->>Toss: OpenFeign - POST /v1/payments/confirm (body: paymentKey, orderId=orderNumber, amount)
    Toss-->>Payment: 승인 실패 (잔액 부족, 카드 오류 등)

    Payment->>Kafka: "payment-result" 이벤트 발행 (PAYMENT_FAILED)
    Payment-->>Client: PAYMENT_CONFIRM_FAILED (결제 승인에 실패했습니다)

    Kafka-->>Payment: payment-result 이벤트 수신
    Payment->>Payment: Payments PENDING -> FAILED
    Note over Client, Kafka: Payment는 FAILED로 기록
```

### 예약 만료 시나리오 (5분 경과, 결제 안 함)

```mermaid
sequenceDiagram
    participant Redis as Redis
    participant Order as order-service
    participant Concert as concert-service

    Redis->>Order: TTL 만료 이벤트 발생
    Order->>Order: Reservations: HOLDING → EXPIRED
    Order->>Concert: RestClient - 좌석 복원 요청
    Concert->>Concert: Seats A1: TEMPORARILY_HELD → AVAILABLE
    Concert->>Concert: Seats A2: TEMPORARILY_HELD → AVAILABLE
    Concert-->>Order: 복원 완료
    Note over Redis, Concert: 다른 사용자가 A1, A2 좌석 선택 가능
```

---

## 동시성 제어 및 오버부킹 방지 전략

### 좌석 선점 - 다층 방어

동일 좌석에 여러 사용자가 동시에 선택 요청하는 상황을 방어한다.

```
10,000명 동시 요청 (좌석 A1)
│
▼ 1차: Redis 분산 락
│  1명 통과, 9,999명 즉시 실패 응답
│  → DB에 불필요한 요청이 도달하지 않음
│
▼ 2차: DB 상태 체크
│  Seats.status == AVAILABLE 인지 확인
│  → Redis 누수 시 방어 (Redis 장애, 락 만료 등)
│
▼ 3차: DB 낙관적 락 (@Version)
│  UPDATE seat SET status='HELD', version=version+1 WHERE version=?
│  → 동시 UPDATE가 실행되더라도 한 건만 성공
│  → 오버부킹 방지의 최종 안전장치
```

| 방어 층 | 수단 | 역할 | 없으면? |
|---------|------|------|--------|
| 1차 | Redis 분산 락 | 동시 요청 진입 차단 | DB에 과부하 |
| 2차 | DB 상태 체크 | 좌석 상태 검증 | Redis 누수 시 무방비 |
| 3차 | DB 낙관적 락 | 동시 UPDATE 최종 방지 | 동시 커밋 시 오버부킹 |

- Redis는 성능을 위한 1차 방어선
- DB가 오버부킹 방지의 최종 보장 (source of truth)

### 결제 승인 - DB 기반 중복 제어 + 토스 웹훅

중복 결제는 DB에서 orderId 기준으로 검증하고, 결제 만료/취소는 토스 웹훅으로 처리한다.

```
POST /api/payments/prepare/{orderId}
-> 주문 존재 여부 + 중복 결제 검증 (DB)
-> 주문번호 채번: O{orderId}{UUID 8자리}
-> { orderId, orderNumber, amount } 반환

POST /api/payments/confirm { paymentKey, orderNumber, orderId, amount }
-> DB에서 orderId로 Payment 조회:
   ▼ 이미 존재 -> DUPLICATE_PAYMENT (중복 결제)
   ▼ 없음      -> 정상 진행
-> paymentKey는 토스에서 결제 인증 완료 시 발급한 값
-> orderNumber는 토스 결제창에 전달한 채번 주문번호

POST /api/webhook/toss (토스 웹훅)
-> 토스의 orderId = 우리 orderNumber로 Payment 조회
-> EXPIRED/ABORTED: Payment PENDING -> FAILED
-> CANCELED: 취소 알림 로깅
```

### 결제 상태 머신 - 이벤트 기반 상태 변경

토스 승인 성공/실패 시 DB 직접 변경이 아닌 Kafka 이벤트를 통해 상태를 변경한다.

```
Payment 생성 (PENDING)
│
├── 토스 승인 성공 -> Kafka "payment-result" (PAYMENT_COMPLETED)
│   -> PaymentResultConsumer: PENDING -> COMPLETED
│
└── 토스 승인 실패 -> Kafka "payment-result" (PAYMENT_FAILED)
    -> PaymentResultConsumer: PENDING -> FAILED
```

### 예약 만료 - TTL 관리

선점 후 결제하지 않은 좌석을 자동 복원한다.

```
Reservations 생성 시 Redis에 TTL 키 등록 (5분)
│
├── 5분 내 결제 완료 → Redis 키 삭제
└── 5분 경과 → Redis 키 만료 이벤트 발생
                → Reservations: EXPIRED
                → Seats: AVAILABLE 복원
```