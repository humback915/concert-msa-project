# Concert Ticketing System

콘서트 좌석 예매 시스템 - MSA 기반 백엔드 서비스

## 기술 스택

| 분류 | 기술 |
|------|------|
| Language | Java 21 |
| Framework | Spring Boot 3.3.11 |
| Database | MySQL 8.0 (서비스별 독립 DB) |
| Cache / Session | Redis 7 |
| Messaging | Apache Kafka (KRaft) |
| Security | Spring Security + Redis 공유 세션 + @PreAuthorize |
| PG 연동 | 토스페이먼츠 API (OpenFeign) |
| Monitoring | Prometheus + Grafana |
| Build | Gradle |
| Container | Docker Compose |

## 서비스 구성

```
                    ┌──────────────────┐
                    │   user-service   │ :8081
                    │  회원/인증(세션)  │
                    └──────────────────┘

┌──────────────────┐  REST   ┌──────────────────┐  OpenFeign  ┌──────────────────┐
│ concert-service  │◄────────│  order-service   │             │ payment-service  │
│ 콘서트/좌석/공연장│         │ 예약/주문/만료처리 │◄────────────│ 결제/환불(토스)   │
│       :8082      │         │      :8083       │             │      :8084       │
└──────────────────┘         └──────────────────┘             └──────────────────┘
        ▲                           ▲                                │
        │              Kafka        │           Kafka                │
        └───────────────────────────┴────────────────────────────────┘
         payment-completed                              payment-result
         payment-refunded
```

| 서비스 | 포트 | 역할 | 인프라 |
|--------|------|------|--------|
| user-service | 8081 | 회원가입, 로그인, 인증 | MySQL, Redis(세션) |
| concert-service | 8082 | 콘서트/회차/좌석/공연장 관리 | MySQL, Redis, Kafka |
| order-service | 8083 | 예약(임시홀드), 주문, 쿠폰, 만료 자동 처리 | MySQL, Redis, Kafka |
| payment-service | 8084 | 결제(토스페이먼츠), 환불 | MySQL, Redis, Kafka |

## 핵심 기능

### 예약 - 주문 - 결제 플로우

```
[order-service] 예약 생성 (POST /api/reservations/hold)
  → [concert-service] 좌석 선점 (Redis 분산 락 + DB 비관적 락 → TEMPORARILY_HELD)
  → [order-service] 예약 Redis TTL 설정 (만료 시 좌석 자동 해제)
  → [order-service] 주문 생성 (POST /api/orders → PENDING_PAYMENT)
  → [payment-service] 결제 준비 (주문번호 채번: O{orderId}{UUID8})
  → [payment-service] 결제 승인 (토스 confirm API)
  → Kafka(payment-completed) → 주문 COMPLETED / 예약 ORDERED / 좌석 SOLD
```

### 동시성 제어 (2단계 방어)

| 단계 | 수단 | 역할 |
|------|------|------|
| 1차 | Redis 분산 락 (SET NX EX) | 동시 요청 진입 차단 |
| 2차 | DB 비관적 락 (SELECT FOR UPDATE) + 상태 체크 | 오버부킹 최종 방지 |

### 관리자 권한 검증

서비스별 Spring Security + Redis 공유 세션 기반으로 `@PreAuthorize("hasRole('ADMIN')")` 적용.

| 서비스 | 대상 컨트롤러 |
|--------|-------------|
| concert-service | ConcertAdmin, VenueAdmin, ConcertCategoryAdmin, VenueSeatAdmin, ConcertScheduleAdmin, SeatAdmin |
| order-service | OrderAdmin, CouponController(createCoupon) |
| payment-service | PaymentAdmin |

### 환불 처리

```
환불 요청 (사용자) → 환불 승인 (ADMIN)
  → 토스 환불 API → DB 상태 변경
  → OrderItem REFUNDED → Kafka → 좌석 AVAILABLE 복원
```

## 실행 방법

### 사전 요구사항

- Docker, Docker Compose
- Java 21, Gradle

### 전체 실행 (Docker Compose)

```bash
# 전체 빌드 + 실행 (인프라 + 서비스 + 모니터링)
docker compose up -d --build

# 전체 중지
docker compose down

# 볼륨 포함 전체 삭제 (DB 데이터 초기화)
docker compose down -v
```

### 인프라만 실행

```bash
# 인프라만 실행 (MySQL x4, Redis, Kafka)
docker compose up -d mysql-user mysql-concert mysql-order mysql-payment redis kafka
```

### 서비스별 Docker 명령어

```bash
# user-service
docker compose up -d --build user-service
docker compose logs -f user-service
docker compose restart user-service

# concert-service
docker compose up -d --build concert-service
docker compose logs -f concert-service
docker compose restart concert-service

# order-service
docker compose up -d --build order-service
docker compose logs -f order-service
docker compose restart order-service

# payment-service
docker compose up -d --build payment-service
docker compose logs -f payment-service
docker compose restart payment-service

# 모니터링 (Prometheus + Grafana)
docker compose up -d prometheus grafana
docker compose logs -f prometheus grafana
```

### 로컬 실행 (인프라는 Docker, 서비스는 로컬)

```bash
# 인프라 실행
docker compose up -d mysql-user mysql-concert mysql-order mysql-payment redis kafka

# 각 서비스 로컬 실행
./gradlew :user-service:bootRun
./gradlew :concert-service:bootRun
./gradlew :order-service:bootRun
./gradlew :payment-service:bootRun
```

### 컨테이너 구성

| 컨테이너 | 포트 | 용도 |
|----------|------|------|
| msa-mysql-user | 3306 | user_db |
| msa-mysql-concert | 3308 | concert_db |
| msa-mysql-order | 3309 | order_db |
| msa-mysql-payment | 3310 | payment_db |
| msa-redis | 6380 | 세션 / 분산 락 / TTL 만료 |
| msa-kafka | 9092 | 이벤트 메시징 |
| msa-user-service | 8081 | user-service |
| msa-concert-service | 8082 | concert-service |
| msa-order-service | 8083 | order-service |
| msa-payment-service | 8084 | payment-service |
| msa-prometheus | 9090 | 메트릭 수집 |
| msa-grafana | 3000 | 대시보드 (admin/admin) |

### 초기 데이터

Docker 컨테이너 최초 생성 시 `docker/init-{service}/01_init.sql`로 자동 초기화됩니다.

| 서비스 | 초기 데이터 |
|--------|-----------|
| concert-service | 올림픽공원 올림픽홀 (300석), 공연 카테고리 9개 |
| user/order/payment | 테이블 생성만 (데이터 없음) |

### 테스트 계정

API를 통해 회원가입 후 DB에서 role 변경:

```bash
# 회원가입
curl -X POST http://localhost:8081/api/users/signup \
  -H "Content-Type: application/json" \
  -d '{"email":"admin@test.com","password":"password123","name":"관리자"}'

# ADMIN 권한 부여 (MySQL)
docker exec msa-mysql-user mysql -uroot -proot user_db \
  -e "UPDATE users SET role='ADMIN' WHERE email='admin@test.com';"
```

## 테스트

```bash
# 전체 테스트
./gradlew test

# 서비스별 테스트
./gradlew :user-service:test
./gradlew :concert-service:test
./gradlew :order-service:test
./gradlew :payment-service:test
```

## 프로젝트 구조

```
concert-msa-project/
├── user-service/          # 회원 / 인증
├── concert-service/       # 콘서트 / 회차 / 좌석 / 공연장
├── order-service/         # 예약 / 주문 / 쿠폰 / 만료 처리
├── payment-service/       # 결제 / 환불 / 토스 연동
├── docker-compose.yml     # 전체 컨테이너 정의
├── docker/                # DB 초기화 스크립트
│   ├── init-user/
│   ├── init-concert/
│   ├── init-order/
│   └── init-payment/
├── monitoring/            # 모니터링 설정
│   ├── prometheus/
│   └── grafana/
└── docs/                  # 설계 문서
    ├── README.md
    ├── MVP.md
    ├── MVP_DETAIL.md
    ├── DOMAIN.md
    ├── PROCESS.md
    ├── IMPLEMENTATION.md
    ├── SCHEDULE.md
    └── issue/
        └── ADMIN_AUTHORIZATION.md
```

## 문서

| 문서 | 설명 |
|------|------|
| [MVP 요약](MVP.md) | 기능 우선순위 (Must/Should/Could) |
| [MVP 상세](MVP_DETAIL.md) | 기능별 상세 요구사항 |
| [도메인 설계서](DOMAIN.md) | ERD, 테이블 정의, API 엔드포인트, 상태 전이 |
| [프로세스 흐름](PROCESS.md) | 시퀀스 다이어그램, 동시성 제어 전략 |
| [구현 정의서](IMPLEMENTATION.md) | Entity/Repository/Service/API 구현 명세 |
| [개발 일정](SCHEDULE.md) | 진행 현황 및 남은 일정 |
