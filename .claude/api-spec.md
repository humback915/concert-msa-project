# API Specification

## user-service (Port 8081)

### AuthController

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| POST | `/api/auth/signup` | No | 회원가입 (이메일 중복 검사) |
| POST | `/api/auth/login` | No | 로그인 (Redis 세션 발급) |
| GET | `/api/auth/logout` | No | 로그아웃 (세션 무효화) |
| GET | `/api/auth/me` | No | 현재 로그인 사용자 정보 조회 |

## concert-service (Port 8082)

### ConcertController / ConcertAdminController

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| GET | `/api/concerts` | No | OPEN 상태 콘서트 목록 조회 |
| POST | `/api/concerts` | Admin | 콘서트 생성 |
| PUT | `/api/concerts/{concertId}` | Admin | 콘서트 수정 |
| DELETE | `/api/concerts/{concertId}` | Admin | 콘서트 삭제 (스케줄 존재 시 실패) |

### ConcertCategoryController / ConcertCategoryAdminController

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| GET | `/api/concert-categories` | No | 전체 카테고리 조회 (계층형) |
| POST | `/api/concert-categories` | Admin | 카테고리 생성 |
| PUT | `/api/concert-categories/{categoryId}` | Admin | 카테고리명 수정 |
| DELETE | `/api/concert-categories/{categoryId}` | Admin | 카테고리 삭제 (하위 카테고리/콘서트 존재 시 실패) |

### ConcertScheduleController / ConcertScheduleAdminController

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| GET | `/api/concerts/{concertId}/schedules` | No | 콘서트 스케줄 목록 조회 |
| POST | `/api/concerts/{concertId}/schedules` | Admin | 스케줄 생성 (공연장 템플릿으로 좌석 자동 생성) |

### VenueController / VenueAdminController

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| GET | `/api/venues` | No | 공연장 목록 조회 |
| POST | `/api/venues` | Admin | 공연장 등록 |
| PUT | `/api/venues/{venueId}` | Admin | 공연장 수정 |
| DELETE | `/api/venues/{venueId}` | Admin | 공연장 삭제 (콘서트 존재 시 실패) |

### VenueSeatController / VenueSeatAdminController

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| GET | `/api/venues/{venueId}/seats` | No | 공연장 좌석 템플릿 조회 |
| POST | `/api/venues/{venueId}/seats` | Admin | 좌석 템플릿 추가 |
| PUT | `/api/venues/{venueId}/seats/{venueSeatId}` | Admin | 좌석 템플릿 수정 |
| DELETE | `/api/venues/{venueId}/seats/{venueSeatId}` | Admin | 좌석 템플릿 삭제 |

### SeatController / SeatAdminController

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| GET | `/api/seats/schedules/{scheduleId}` | No | 스케줄별 좌석 목록 조회 (VenueSeat 정보 포함) |
| PATCH | `/api/seats/{seatId}/hold` | No | 좌석 임시 점유 (TEMPORARILY_HELD) |
| PATCH | `/api/seats/{seatId}/sold` | No | 좌석 판매 확정 (SOLD) |
| PATCH | `/api/seats/{seatId}/release` | No | 좌석 해제 (AVAILABLE) |
| PATCH | `/api/seats/{seatId}/price` | Admin | 좌석 가격 조정 |

## order-service (Port 8083)

### ReservationController

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| POST | `/api/reservations/hold` | User | 좌석 예약 (기존 예약에 추가 또는 새로 생성) |
| GET | `/api/reservations/schedules/{scheduleId}` | User | 스케줄별 현재 진행 중인 예약 조회 |

### OrderController / OrderAdminController

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| POST | `/api/orders` | User | 예약 기반 주문 생성 (PENDING_PAYMENT) |
| GET | `/api/orders` | User | 내 주문 목록 조회 (최근 1년, 페이지네이션) |
| POST | `/api/orders/{orderId}/cancel-request` | User | 주문 취소 요청 |
| POST | `/api/orders/{orderId}/refund-request` | User | 환불 요청 |
| POST | `/api/orders/{orderId}/cancel-approve` | Admin | 취소 요청 승인 |
| POST | `/api/orders/{orderId}/refund-approve` | Admin | 환불 요청 승인 |

### OrderInternalController (Internal API)

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| GET | `/api/internal/orders/{orderId}` | No | 주문 정보 조회 (payment-service용) |
| PATCH | `/api/internal/orders/{orderId}/refund-request` | No | OrderItem → REFUND_REQUESTED |
| PATCH | `/api/internal/orders/{orderId}/refunded` | No | OrderItem → REFUNDED |

### CouponController

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| POST | `/api/coupons` | Admin | 쿠폰 생성 |
| GET | `/api/coupons` | No | 쿠폰 목록 조회 (페이지네이션) |
| GET | `/api/coupons/{couponId}` | No | 쿠폰 상세 조회 |
| POST | `/api/coupons/issue` | User | 쿠폰 발급 |

## payment-service (Port 8084)

### PaymentController / PaymentAdminController

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| POST | `/api/payments/prepare/{orderId}` | No | 결제 준비 (orderNumber 생성, 금액 반환) |
| POST | `/api/payments/confirm` | No | Toss API로 결제 승인 |
| POST | `/api/payments/refund` | No | 환불 요청 |
| POST | `/api/payments/refund/approve` | Admin | 환불 승인 |

### TossWebhookController

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| POST | `/api/webhook/toss` | No | Toss Payments 웹훅 (PAYMENT_STATUS_CHANGED) |

## Auth Legend

| Label | Description |
|-------|-------------|
| No | 인증 불필요 |
| User | 로그인 사용자 (세션 기반) |
| Admin | `@PreAuthorize("hasRole('ADMIN')")` |