# Concert Ticketing - 도메인 설계서

## MSA 서비스 구성

| 서비스 | 포트 | 역할 | 핵심 도메인 | 인프라 |
|--------|------|------|------------|--------|
| user-service | 8081 | 회원가입, 로그인, 인증 | User | MySQL, Redis(세션) |
| concert-service | 8082 | 콘서트/스케줄/좌석/공연장/카테고리 관리 | Concert, ConcertCategory, ConcertSchedule, Seat, Venue, VenueSeat | MySQL |
| order-service | 8083 | 예약(임시홀드), 주문, 쿠폰, 예약 만료 자동 처리 | Reservation, ReservationSeat, Order, OrderItem, Coupon, CouponUser | MySQL, Redis(세션+만료키) |
| payment-service | 8084 | 결제(토스페이먼츠), 환불 | Payment, PaymentRefund | MySQL, Kafka |

---

## 인프라 구성

| 컴포넌트 | 컨테이너명 | 호스트 포트 | 설정 |
|----------|-----------|-----------|------|
| MySQL (user) | msa-mysql-user | 3306 | user_db |
| MySQL (concert) | msa-mysql-concert | 3308 | concert_db |
| MySQL (order) | msa-mysql-order | 3309 | order_db |
| MySQL (payment) | msa-mysql-payment | 3310 | payment_db |
| Redis | msa-redis | 6380 | `notify-keyspace-events Ex` (키 만료 이벤트 활성화) |
| Kafka | msa-kafka | 9092 | 결제/환불 이벤트 비동기 통신 (KRaft 모드) |

---

## 도메인 관계도 (ERD)

![ERD.png](ERD.png)

<details>
<summary>ERD Mermaid 코드</summary>

```mermaid
erDiagram
    Venues {
        BIGINT id PK
        VARCHAR name
        DATETIME createdDate
        DATETIME updatedDate
    }

    VenueSeats {
        BIGINT id PK
        BIGINT venueId FK
        VARCHAR section
        VARCHAR row
        VARCHAR seatNumber
        DATETIME createdDate
        DATETIME updatedDate
    }

    ConcertCategories {
        BIGINT id PK
        VARCHAR name "NOT NULL"
        BIGINT parentId FK "nullable, 상위 카테고리"
        DATETIME createdDate
        DATETIME updatedDate
    }

    Concerts {
        BIGINT id PK
        BIGINT venueId FK
        BIGINT categoryId FK "nullable"
        VARCHAR name
        TEXT description
        VARCHAR status "OPEN, CLOSED"
        DATETIME createdDate
        DATETIME updatedDate
    }

    ConcertSchedules {
        BIGINT id PK
        BIGINT concertId FK
        DATETIME performanceDate
        DATETIME bookingStartDate
        DATETIME bookingEndDate
        VARCHAR status "AVAILABLE, SOLD_OUT, CANCELLED"
        DATETIME createdDate
        DATETIME updatedDate
    }

    Seats {
        BIGINT id PK
        BIGINT scheduleId FK
        BIGINT venueSeatId FK
        BIGINT price
        VARCHAR status "AVAILABLE, TEMPORARILY_HELD, SOLD"
        DATETIME createdDate
        DATETIME updatedDate
    }

    Users {
        BIGINT id PK
        VARCHAR email
        VARCHAR password
        VARCHAR name
        VARCHAR gender "MALE, FEMALE"
        DATE birthDate
        VARCHAR phone
        VARCHAR role "USER, ADMIN"
        VARCHAR status "ACTIVE, DELETED"
        DATETIME createdDate
        DATETIME updatedDate
    }

    Reservations {
        BIGINT id PK
        BIGINT userId FK
        BIGINT scheduleId FK
        VARCHAR status "HOLDING, ORDERED, EXPIRED, CANCELLED"
        DATETIME expiredDate
        DATETIME createdDate
        DATETIME updatedDate
    }

    ReservationSeats {
        BIGINT id PK
        BIGINT reservationId FK
        BIGINT seatId FK
        BIGINT price
        DATETIME createdDate
    }

    Orders {
        BIGINT id PK
        BIGINT userId FK
        BIGINT reservationId FK
        BIGINT totalAmount
        BIGINT discountAmount "nullable, 쿠폰 할인 금액"
        BIGINT couponUserId "nullable, 사용된 쿠폰"
        VARCHAR status "PENDING_PAYMENT, COMPLETED"
        DATETIME createdDate
        DATETIME updatedDate
    }

    Coupons {
        BIGINT id PK
        VARCHAR couponName "NOT NULL"
        VARCHAR couponType "PERCENTAGE, FIXED_AMOUNT"
        BIGINT discountValue "NOT NULL"
        BIGINT minOrderAmount "NOT NULL"
        BIGINT maxDiscountAmount "NOT NULL"
        DATETIME startDate "NOT NULL"
        DATETIME endDate "NOT NULL"
        INT usageLimit "NOT NULL"
        INT issuedCount "NOT NULL"
        BOOLEAN isActive "NOT NULL"
        DATETIME createdDate
        DATETIME updatedDate
    }

    CouponUsers {
        BIGINT id PK
        BIGINT couponId FK
        BIGINT userId FK
        VARCHAR code "NOT NULL, UNIQUE"
        VARCHAR status "ISSUED, USED"
        DATETIME createdDate
        DATETIME updatedDate
    }

    OrderItems {
        BIGINT id PK
        BIGINT orderId FK
        BIGINT seatId FK
        BIGINT price
        VARCHAR status "ORDERED, CANCEL_REQUESTED, CANCELLED, REFUND_REQUESTED, REFUNDED"
        DATETIME createdDate
    }

    Payments {
        BIGINT id PK
        BIGINT orderId FK
        VARCHAR paymentKey "nullable, 토스 발급"
        BIGINT totalAmount
        BIGINT refundedAmount
        VARCHAR method
        VARCHAR idempotencyKey "NOT NULL, UNIQUE"
        VARCHAR status "PENDING, COMPLETED, FAILED, PARTIALLY_REFUNDED, REFUNDED"
        DATETIME createdDate
        DATETIME updatedDate
    }

    PaymentRefunds {
        BIGINT id PK
        BIGINT paymentId FK
        BIGINT orderItemId FK "nullable"
        VARCHAR type "FULL, PARTIAL"
        BIGINT refundAmount
        VARCHAR reason
        VARCHAR status "REQUESTED, APPROVED, COMPLETED, REJECTED, FAILED"
        DATETIME requestedDate
        DATETIME processedDate
        DATETIME createdDate
        DATETIME updatedDate
    }

    Venues ||--o{ VenueSeats : "has"
    Venues ||--o{ Concerts : "hosts"
    ConcertCategories ||--o{ ConcertCategories : "parent"
    ConcertCategories ||--o{ Concerts : "categorizes"
    Concerts ||--o{ ConcertSchedules : "has"
    ConcertSchedules ||--o{ Seats : "has"
    VenueSeats ||--o{ Seats : "template"
    Users ||--o{ Reservations : "makes"
    ConcertSchedules ||--o{ Reservations : "for"
    Reservations ||--o{ ReservationSeats : "contains"
    Seats ||--o{ ReservationSeats : "reserved"
    Users ||--o{ Orders : "places"
    Reservations ||--|| Orders : "converts"
    Orders ||--o{ OrderItems : "contains"
    Seats ||--o{ OrderItems : "ordered"
    Coupons ||--o{ CouponUsers : "issued"
    CouponUsers ||--o| Orders : "applied"
    Orders ||--|| Payments : "paid"
    Payments ||--o{ PaymentRefunds : "refunds"
    OrderItems ||--o{ PaymentRefunds : "target"
```

</details>

---

## 테이블 정의

### Venues (공연장)

| MySQL 타입 | 컬럼 | 설명 | 제약 |
|------------|------|------|------|
| BIGINT | id | 공연장 ID | PK |
| VARCHAR(255) | name | 공연장명 | |
| DATETIME | createdDate | 생성일시 | |
| DATETIME | updatedDate | 수정일시 | |

### VenueSeats (공연장 좌석 템플릿)

| MySQL 타입 | 컬럼 | 설명 | 제약 |
|------------|------|------|------|
| BIGINT | id | 좌석 템플릿 ID | PK |
| BIGINT | venueId | 공연장 | FK |
| VARCHAR(50) | section | 구역 | |
| VARCHAR(10) | row | 열 | |
| VARCHAR(10) | seatNumber | 좌석 번호 | |
| DATETIME | createdDate | 생성일시 | |
| DATETIME | updatedDate | 수정일시 | |

### ConcertCategories (공연 카테고리)

| MySQL 타입 | 컬럼 | 설명 | 제약 |
|------------|------|------|------|
| BIGINT | id | 카테고리 ID | PK |
| VARCHAR(100) | name | 카테고리명 | NOT NULL |
| BIGINT | parentId | 상위 카테고리 | FK (self-referencing), nullable |
| DATETIME | createdDate | 생성일시 | |
| DATETIME | updatedDate | 수정일시 | |

### Concerts (콘서트)

| MySQL 타입 | 컬럼 | 설명 | 제약 |
|------------|------|------|------|
| BIGINT | id | 콘서트 ID | PK |
| BIGINT | venueId | 공연장 | FK |
| BIGINT | categoryId | 카테고리 | FK, nullable |
| VARCHAR(255) | name | 콘서트명 | |
| TEXT | description | 설명 | |
| VARCHAR(20) | status | 상태 - OPEN(예매 가능), CLOSED(예매 마감) | Enum: ConcertStatus |
| DATETIME | createdDate | 생성일시 | |
| DATETIME | updatedDate | 수정일시 | |

### ConcertSchedules (회차)

| MySQL 타입 | 컬럼 | 설명 | 제약 |
|------------|------|------|------|
| BIGINT | id | 회차 ID | PK |
| BIGINT | concertId | 콘서트 | FK |
| DATETIME | performanceDate | 공연 일시 | |
| DATETIME | bookingStartDate | 예매 시작 일시 | |
| DATETIME | bookingEndDate | 예매 종료 일시 | |
| VARCHAR(20) | status | 상태 - AVAILABLE(예매 가능), SOLD_OUT(매진), CANCELLED(취소됨) | Enum: ScheduleStatus |
| DATETIME | createdDate | 생성일시 | |
| DATETIME | updatedDate | 수정일시 | |

### Seats (좌석)

| MySQL 타입 | 컬럼 | 설명 | 제약 |
|------------|------|------|------|
| BIGINT | id | 좌석 ID | PK |
| BIGINT | scheduleId | 회차 | FK |
| BIGINT | venueSeatId | 좌석 템플릿 | FK |
| BIGINT | price | 가격 | |
| VARCHAR(30) | status | 상태 - AVAILABLE(선택 가능), TEMPORARILY_HELD(임시 선점), SOLD(판매 완료) | Enum: SeatStatus |
| DATETIME | createdDate | 생성일시 | |
| DATETIME | updatedDate | 수정일시 | |

### Users (사용자)

| MySQL 타입 | 컬럼 | 설명 | 제약 |
|------------|------|------|------|
| BIGINT | id | 사용자 ID | PK |
| VARCHAR(100) | email | 이메일 | UNIQUE, NOT NULL |
| VARCHAR(255) | password | 비밀번호 (BCrypt 암호화) | NOT NULL |
| VARCHAR(50) | name | 이름 | NOT NULL |
| VARCHAR(10) | gender | 성별 - MALE(남성), FEMALE(여성) | Enum: Gender |
| DATE | birthDate | 생년월일 | |
| VARCHAR(20) | phone | 핸드폰 번호 (010-1234-5678) | |
| VARCHAR(20) | role | 권한 - USER(일반 사용자), ADMIN(관리자) | Enum: UserRole, NOT NULL |
| VARCHAR(20) | status | 상태 - ACTIVE(활성), DELETED(탈퇴) | Enum: UserStatus, NOT NULL |
| DATETIME | createdDate | 생성일시 | |
| DATETIME | updatedDate | 수정일시 | |

### Reservations (예약)

| MySQL 타입 | 컬럼 | 설명 | 제약 |
|------------|------|------|------|
| BIGINT | id | 예약 ID | PK |
| BIGINT | userId | 사용자 ID | FK |
| BIGINT | scheduleId | 회차 ID | FK |
| VARCHAR(20) | status | 상태 - HOLDING(임시 홀드), ORDERED(주문 완료), EXPIRED(만료), CANCELLED(취소) | Enum: ReservationStatus |
| DATETIME | expiredDate | 만료 시간 | |
| DATETIME | createdDate | 생성일시 | |
| DATETIME | updatedDate | 수정일시 | |

### ReservationSeats (예약 좌석)

| MySQL 타입 | 컬럼 | 설명 | 제약 |
|------------|------|------|------|
| BIGINT | id | 예약좌석 ID | PK |
| BIGINT | reservationId | 예약 | FK |
| BIGINT | seatId | 좌석 ID | FK |
| BIGINT | price | 가격 | |
| DATETIME | createdDate | 생성일시 | |

### Orders (주문)

| MySQL 타입 | 컬럼 | 설명 | 제약 |
|------------|------|------|------|
| BIGINT | id | 주문 ID | PK |
| BIGINT | userId | 사용자 ID | FK |
| BIGINT | reservationId | 예약 | FK |
| BIGINT | totalAmount | 총 결제 금액 | |
| BIGINT | discountAmount | 쿠폰 할인 금액 | nullable |
| BIGINT | couponUserId | 사용된 쿠폰 발급 ID | nullable |
| VARCHAR(30) | status | 상태 - PENDING_PAYMENT(결제 대기), COMPLETED(결제 완료) | Enum: OrderStatus |
| DATETIME | createdDate | 생성일시 | |
| DATETIME | updatedDate | 수정일시 | |

### OrderItems (주문 항목)

| MySQL 타입 | 컬럼 | 설명 | 제약 |
|------------|------|------|------|
| BIGINT | id | 주문항목 ID | PK |
| BIGINT | orderId | 주문 | FK |
| BIGINT | seatId | 좌석 ID | FK |
| BIGINT | price | 가격 | |
| VARCHAR(30) | status | 상태 - ORDERED(주문됨), CANCEL_REQUESTED(취소 요청), CANCELLED(취소됨), REFUND_REQUESTED(환불 요청), REFUNDED(환불됨) | Enum: OrderItemStatus |
| DATETIME | createdDate | 생성일시 | |

### Coupons (쿠폰)

| MySQL 타입 | 컬럼 | 설명 | 제약 |
|------------|------|------|------|
| BIGINT | id | 쿠폰 ID | PK |
| VARCHAR(100) | couponName | 쿠폰명 | NOT NULL |
| VARCHAR(30) | couponType | 유형 - PERCENTAGE(비율 할인), FIXED_AMOUNT(정액 할인) | Enum: CouponType, NOT NULL |
| BIGINT | discountValue | 할인 값 (비율: %, 정액: 원) | NOT NULL |
| BIGINT | minOrderAmount | 최소 주문 금액 | NOT NULL |
| BIGINT | maxDiscountAmount | 최대 할인 금액 | NOT NULL |
| DATETIME | startDate | 유효 시작일 | NOT NULL |
| DATETIME | endDate | 유효 종료일 | NOT NULL |
| INT | usageLimit | 발급 상한 | NOT NULL |
| INT | issuedCount | 발급 수 | NOT NULL |
| TINYINT(1) | isActive | 활성 여부 | NOT NULL |
| DATETIME | createdDate | 생성일시 | |
| DATETIME | updatedDate | 수정일시 | |

### CouponUsers (쿠폰 발급)

| MySQL 타입 | 컬럼 | 설명 | 제약 |
|------------|------|------|------|
| BIGINT | id | 발급 ID | PK |
| BIGINT | couponId | 쿠폰 | FK |
| BIGINT | userId | 사용자 | FK |
| VARCHAR(36) | code | 쿠폰 코드 (UUID) | NOT NULL, UNIQUE |
| VARCHAR(30) | status | 상태 - ISSUED(발급됨), USED(사용됨) | Enum: CouponUserStatus, NOT NULL |
| DATETIME | createdDate | 생성일시 | |
| DATETIME | updatedDate | 수정일시 | |

### Payments (결제)

| MySQL 타입 | 컬럼 | 설명 | 제약 |
|------------|------|------|------|
| BIGINT | id | 결제 ID | PK |
| BIGINT | orderId | 주문 | FK |
| VARCHAR(255) | paymentKey | 결제키 (토스에서 결제 인증 시 발급) | nullable |
| BIGINT | totalAmount | 총 결제 금액 | NOT NULL |
| BIGINT | refundedAmount | 환불 누적 금액 | NOT NULL, DEFAULT 0 |
| VARCHAR(50) | method | 결제 수단 | nullable |
| VARCHAR(255) | idempotencyKey | 멱등성 키 | NOT NULL, UNIQUE |
| VARCHAR(30) | status | 상태 - PENDING(결제 대기), COMPLETED(결제 완료), FAILED(결제 실패), PARTIALLY_REFUNDED(부분 환불), REFUNDED(전체 환불) | Enum: PaymentStatus |
| DATETIME | createdDate | 생성일시 | |
| DATETIME | updatedDate | 수정일시 | |

### PaymentRefunds (환불)

| MySQL 타입 | 컬럼 | 설명 | 제약 |
|------------|------|------|------|
| BIGINT | id | 환불 ID | PK |
| BIGINT | paymentId | 결제 | FK |
| BIGINT | orderItemId | 주문항목 | FK, nullable |
| VARCHAR(20) | type | 환불 유형 - FULL(전체 환불), PARTIAL(부분 환불) | Enum: RefundType |
| BIGINT | refundAmount | 환불 금액 | |
| VARCHAR(500) | reason | 환불 사유 | |
| VARCHAR(20) | status | 상태 - REQUESTED(환불 요청), APPROVED(승인), COMPLETED(환불 완료), REJECTED(거절), FAILED(처리 실패) | Enum: RefundStatus |
| DATETIME | requestedDate | 요청일시 | |
| DATETIME | processedDate | 처리일시 | |
| DATETIME | createdDate | 생성일시 | |
| DATETIME | updatedDate | 수정일시 | |

---

## 서비스 간 통신

### 동기 통신 (REST)

| 호출 서비스 | 대상 서비스 | 엔드포인트 | 메서드 | 방식 | 용도 |
|------------|-----------|-----------|--------|------|------|
| order-service | concert-service | `/api/seats/{seatId}/hold` | PATCH | RestClient | 좌석 임시 선점 |
| order-service | concert-service | `/api/seats/{seatId}/release` | PATCH | RestClient | 좌석 복원 (만료 시) |
| order-service | concert-service | `/api/seats/{seatId}/sold` | PATCH | RestClient | 좌석 판매 확정 |
| payment-service | order-service | `/api/internal/orders/{orderId}` | GET | OpenFeign | 주문 정보 조회 (금액 검증) |
| payment-service | order-service | `/api/internal/orders/{orderId}/refund-request` | PATCH | OpenFeign | OrderItem 상태 REFUND_REQUESTED 변경 |
| payment-service | order-service | `/api/internal/orders/{orderId}/refunded` | PATCH | OpenFeign | OrderItem 상태 REFUNDED 변경 |
| payment-service | 토스페이먼츠 | `/v1/payments/confirm` | POST | OpenFeign | 결제 승인 (body only) |
| payment-service | 토스페이먼츠 | `/v1/payments/{paymentKey}/cancel` | POST | OpenFeign | 결제 취소 (환불) |
| 토스페이먼츠 | payment-service | `/api/webhook/toss` | POST | Webhook | 결제 상태 변경 알림 (EXPIRED/ABORTED/CANCELED) |

### 비동기 통신 (Kafka)

| 토픽 | 발행 서비스 | 소비 서비스 | 용도 |
|------|-----------|-----------|------|
| `payment-result` | payment-service | payment-service | Payment 상태 변경 (PENDING -> COMPLETED/FAILED) |
| `payment-completed` | payment-service | concert-service, order-service | 좌석 SOLD 확정, 주문 COMPLETED / 예약 ORDERED |
| `payment-refunded` | payment-service | concert-service | 좌석 AVAILABLE 복원 |

---

## 예약 만료 자동 처리

좌석 선점(HOLDING) 시 5분 TTL을 설정하며, 만료된 예약을 자동으로 처리한다.

### 처리 방식

| 방식 | 역할 | 트리거 |
|------|------|--------|
| Redis TTL 이벤트 | 메인 - 즉시 처리 | `reservation:expire:{reservationId}` 키 만료 시 |
| @Scheduled (30초) | 백업 - 유실 방지 | DB에서 `status=HOLDING AND expiredDate < now` 조회 |

### 처리 흐름

```
[holdSeat 호출]
  → concert-service PATCH /api/seats/{seatId}/hold
  → 예약 생성 또는 좌석 추가
  → Redis 키 설정: reservation:expire:{reservationId}, TTL=5분
     (좌석 추가 시 기존 키 TTL 갱신)

[Redis TTL 만료 이벤트] ← 메인
  → ReservationExpireListener.onMessage()
  → ReservationService.expireReservation(reservationId)
    → 예약 상태: HOLDING → EXPIRED
    → 각 좌석: concert-service PATCH /api/seats/{seatId}/release

[@Scheduled 30초 주기] ← 백업
  → ReservationExpireScheduler.expireOverdueReservations()
  → DB 조회 후 동일한 expireReservation() 호출
```

### 관련 컴포넌트

| 파일 | 위치 (order-service) | 역할 |
|------|---------------------|------|
| RedisConfig | `global/config/` | RedisTemplate 빈 + Keyspace Notification 리스너 등록 |
| ReservationExpireListener | `domain/reservation/listener/` | Redis 키 만료 이벤트 수신 → 만료 처리 |
| ReservationExpireScheduler | `domain/reservation/scheduler/` | 30초 주기 DB 조회 → 만료 보정 처리 |
| ReservationService | `domain/reservation/service/` | `expireReservation()` - 상태 변경 + 좌석 release |
| ConcertServiceClient | `global/external/client/` | `releaseSeat()` - concert-service 좌석 복원 API 호출 |

### 설정 외부화

`application.yml`의 `reservation` 프리픽스로 관리하며, `ReservationProperties` 객체로 주입한다.

| yml 키 | 필드명 | 기본값 | 설명 |
|--------|--------|--------|------|
| `reservation.hold-minutes` | `holdMinutes` | `5` | 좌석 선점 유지 시간 (분) |
| `reservation.expire-key-prefix` | `expireKeyPrefix` | `reservation:expire:` | Redis 만료 키 접두사 |
| `reservation.expire-schedule-rate` | `expireScheduleRate` | `30000` | 스케줄러 실행 주기 (ms) |

---

## API 엔드포인트

### order-service - 예약 (`/api/reservations`)

| 메서드 | 엔드포인트 | 설명 | 요청 |
|--------|-----------|------|------|
| POST | `/api/reservations/hold` | 좌석 선점 | `{ "scheduleId": 1, "seatId": 5 }` |
| GET | `/api/reservations/schedules/{scheduleId}` | 현재 선점 중인 예약 조회 | - |

### payment-service - 결제 (`/api/payments`)

| 메서드 | 엔드포인트 | 설명 | 비고 |
|--------|-----------|------|------|
| POST | `/api/payments/prepare/{orderId}` | 결제 준비 | 주문 검증 + 주문번호 채번 + orderId/orderNumber/amount 반환 |
| POST | `/api/payments/confirm` | 결제 승인 | body: paymentKey(토스 발급), orderNumber(채번), orderId, amount |
| POST | `/api/payments/refund` | 환불 요청 | PaymentController, body: paymentId/orderItemId/type/refundAmount/reason |
| POST | `/api/payments/refund/approve` | 환불 승인 | ADMIN, PaymentAdminController, body: paymentId/refundId |
| POST | `/api/webhook/toss` | 토스 웹훅 수신 | PAYMENT_STATUS_CHANGED (만료/취소 처리) |

### order-service - 내부 API (`/api/internal`)

| 메서드 | 엔드포인트 | 설명 | 비고 |
|--------|-----------|------|------|
| GET | `/api/internal/orders/{orderId}` | 주문 정보 조회 | payment-service에서 호출 |
| PATCH | `/api/internal/orders/{orderId}/refund-request` | OrderItem 환불 요청 상태 변경 | payment-service에서 호출, ?orderItemId= (부분 환불 시) |
| PATCH | `/api/internal/orders/{orderId}/refunded` | OrderItem 환불 완료 상태 변경 | payment-service에서 호출, ?orderItemId= (부분 환불 시) |

### concert-service - 카테고리 (`/api/concert-categories`)

| 메서드 | 엔드포인트 | 설명 | 비고 |
|--------|-----------|------|------|
| POST | `/api/concert-categories` | 카테고리 생성 | ADMIN |
| PUT | `/api/concert-categories/{categoryId}` | 카테고리 수정 | ADMIN |
| DELETE | `/api/concert-categories/{categoryId}` | 카테고리 삭제 | ADMIN, 하위 카테고리/콘서트 존재 시 불가 |

### order-service - 쿠폰 (`/api/coupons`)

| 메서드 | 엔드포인트 | 설명 | 비고 |
|--------|-----------|------|------|
| POST | `/api/coupons` | 쿠폰 생성 | ADMIN |
| GET | `/api/coupons` | 쿠폰 목록 조회 | 페이징 |
| GET | `/api/coupons/{couponId}` | 쿠폰 상세 조회 | |
| POST | `/api/coupons/issue` | 쿠폰 발급 | 사용자, 발급 수량/유효기간 검증 |

### concert-service - 좌석 (`/api/seats`)

| 메서드 | 엔드포인트 | 설명 |
|--------|-----------|------|
| GET | `/api/seats/schedules/{scheduleId}` | 회차별 좌석 목록 조회 |
| PATCH | `/api/seats/{seatId}/hold` | 좌석 임시 선점 |
| PATCH | `/api/seats/{seatId}/sold` | 좌석 판매 확정 |
| PATCH | `/api/seats/{seatId}/release` | 좌석 복원 |

---

## 좌석 상태 전이 (concert-service)

```
AVAILABLE ──hold──→ TEMPORARILY_HELD ──sold──→ SOLD
    ↑                      │
    └───────release─────────┘
```

| 전이 | 엔드포인트 | 트리거 |
|------|-----------|--------|
| AVAILABLE → TEMPORARILY_HELD | `PATCH /api/seats/{id}/hold` | 사용자 좌석 선점 |
| TEMPORARILY_HELD → SOLD | `PATCH /api/seats/{id}/sold` | 주문 확정 |
| TEMPORARILY_HELD → AVAILABLE | `PATCH /api/seats/{id}/release` | 예약 만료 자동 처리 |

---

## 예약 상태 전이 (order-service)

```
HOLDING ──주문 완료──→ ORDERED
   │
   ├──만료(5분)──→ EXPIRED
   │
   └──사용자 취소──→ CANCELLED
```

---

## 결제 상태 전이 (payment-service)

```
PENDING ──토스 승인 성공──→ COMPLETED ──부분 환불──→ PARTIALLY_REFUNDED ──전액 환불──→ REFUNDED
   │                          │
   └──토스 승인 실패──→ FAILED    └──전액 환불──→ REFUNDED
```

| 전이 | 트리거 | 처리 방식 |
|------|--------|----------|
| PENDING -> COMPLETED | 토스 결제 승인 성공 | Kafka payment-result (PaymentResultConsumer) |
| PENDING -> FAILED | 토스 결제 승인 실패 | Kafka payment-result (PaymentResultConsumer) |
| COMPLETED -> PARTIALLY_REFUNDED | 부분 환불 승인 | PaymentProcessService.processRefundApproval |
| COMPLETED/PARTIALLY_REFUNDED -> REFUNDED | 전액 환불 승인 | PaymentProcessService.processRefundApproval |

---

