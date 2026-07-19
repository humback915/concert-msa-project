# 구현 정의서 (Repository / Service / API)

## 콘서트 Concert ✅ 구현 완료

### 1. Entity
- Concert (concerts 테이블) — BaseEntity 상속
- ConcertStatus enum: OPEN, CLOSED (global/enums)
- 필드 레벨 @Setter: name, description, status

### 2. Repository 작성
- ConcertRepository — findAllByStatus, existsByVenueId

### 3. Service 구현
- [Must] ✅ 콘서트 목록 조회 (status=OPEN) — ConcertService.getConcerts
- [Should] ✅ 콘서트 생성 (ADMIN) — ConcertService.createConcert
- [Should] ✅ 콘서트 수정 (ADMIN) — ConcertService.updateConcert
- [Should] ✅ 콘서트 삭제 (ADMIN, 회차 존재 시 삭제 불가) — ConcertService.deleteConcert

### 4. API 엔드포인트 (ConcertController + ConcertAdminController 분리)
- [Must] ✅ GET /api/concerts - 콘서트 목록 조회
- [Should] ✅ POST /api/concerts - 콘서트 생성 (ADMIN)
- [Should] ✅ PUT /api/concerts/{concertId} - 콘서트 수정 (ADMIN)
- [Should] ✅ DELETE /api/concerts/{concertId} - 콘서트 삭제 (ADMIN)

---

## 공연 카테고리 ConcertCategory ✅ 구현 완료

### 1. Entity
- ConcertCategory (concert_categories 테이블) — BaseEntity 상속
- 필드: name, parentId (자기 참조, nullable)
- 계층 구조 지원 (상위-하위 카테고리)

### 2. Repository 작성
- ConcertCategoryRepository — findAllByParentId, existsByParentId

### 3. Service 구현
- ✅ 카테고리 목록 조회 — ConcertCategoryService.getCategories
- [Should] ✅ 카테고리 생성 (ADMIN) — ConcertCategoryAdminService.createCategory
- [Should] ✅ 카테고리 수정 (ADMIN) — ConcertCategoryAdminService.updateCategory
- [Should] ✅ 카테고리 삭제 (ADMIN, 하위 카테고리/연결된 콘서트 존재 시 삭제 불가) — ConcertCategoryAdminService.deleteCategory

### 4. API 엔드포인트 (ConcertCategoryAdminController)
- [Should] ✅ POST /api/concert-categories - 카테고리 생성 (ADMIN)
- [Should] ✅ PUT /api/concert-categories/{categoryId} - 카테고리 수정 (ADMIN)
- [Should] ✅ DELETE /api/concert-categories/{categoryId} - 카테고리 삭제 (ADMIN)

---

## 회차 ConcertSchedule ✅ 구현 완료

### 1. Entity
- ConcertSchedule (concert_schedules 테이블) — BaseEntity 상속
- ScheduleStatus enum: AVAILABLE, SOLD_OUT, CANCELLED (global/enums)
- 필드 레벨 @Setter: performanceDate, bookingStartDate, bookingEndDate, status

### 2. Repository 작성
- ConcertScheduleRepository — findAllByConcertId, existsByConcertId

### 3. Service 구현
- [Must] ✅ 특정 콘서트의 회차 목록 조회 — ConcertScheduleService.getSchedules
- [Should] ✅ 회차 추가 (공연장 좌석 템플릿 기반 Seat 일괄 생성) — ConcertScheduleService.createSchedule

### 4. API 엔드포인트 (ConcertScheduleController + ConcertScheduleAdminController 분리)
- [Must] ✅ GET /api/concerts/{concertId}/schedules - 회차 목록 조회
- [Should] ✅ POST /api/concerts/{concertId}/schedules - 회차 추가 (ADMIN)

---

## 공연장 Venue ✅ 구현 완료

### 1. Entity
- Venue (venues 테이블) — BaseEntity 상속
- 필드 레벨 @Setter: name

### 2. Repository 작성
- VenueRepository

### 3. Service 구현
- ✅ 공연장 목록 조회 — VenueService.getVenues
- [Should] ✅ 공연장 등록 (ADMIN) — VenueService.createVenue
- [Should] ✅ 공연장 수정 (ADMIN) — VenueService.updateVenue
- [Should] ✅ 공연장 삭제 (ADMIN, 연결된 콘서트 존재 시 삭제 불가) — VenueService.deleteVenue

### 4. API 엔드포인트 (VenueController + VenueAdminController 분리)
- ✅ GET /api/venues - 공연장 목록 조회
- [Should] ✅ POST /api/venues - 공연장 등록 (ADMIN)
- [Should] ✅ PUT /api/venues/{venueId} - 공연장 수정 (ADMIN)
- [Should] ✅ DELETE /api/venues/{venueId} - 공연장 삭제 (ADMIN)

---

## 공연장 좌석 템플릿 VenueSeat ✅ 구현 완료

### 1. Entity
- VenueSeat (venue_seats 테이블) — BaseEntity 상속
- 필드 레벨 @Setter: section, seatRow, seatNumber

### 2. Repository 작성
- VenueSeatRepository — findAllByVenueId

### 3. Service 구현
- ✅ 좌석 템플릿 조회 — VenueSeatService.getVenueSeats
- [Should] ✅ 좌석 템플릿 추가 (ADMIN) — VenueSeatService.createVenueSeat
- [Should] ✅ 좌석 템플릿 수정 (ADMIN) — VenueSeatService.updateVenueSeat
- [Should] ✅ 좌석 템플릿 삭제 (ADMIN) — VenueSeatService.deleteVenueSeat

### 4. API 엔드포인트 (VenueSeatController + VenueSeatAdminController 분리)
- ✅ GET /api/venues/{venueId}/seats - 좌석 템플릿 조회
- [Should] ✅ POST /api/venues/{venueId}/seats - 좌석 템플릿 추가 (ADMIN)
- [Should] ✅ PUT /api/venues/{venueId}/seats/{venueSeatId} - 좌석 템플릿 수정 (ADMIN)
- [Should] ✅ DELETE /api/venues/{venueId}/seats/{venueSeatId} - 좌석 템플릿 삭제 (ADMIN)

---

## 좌석 Seat ✅ 구현 완료

### 1. Entity
- Seat (seats 테이블) — BaseEntity 상속
- SeatStatus enum: AVAILABLE, TEMPORARILY_HELD, SOLD (global/enums)
- 필드 레벨 @Setter: price, status

### 2. Repository 작성
- SeatRepository — findAllByScheduleId

### 3. Service 구현 (SeatService + SeatAdminService 분리)
- [Must] ✅ 특정 회차의 좌석 목록 조회 (VenueSeat 정보 포함) — SeatService.getSeats
- [Must] ✅ 좌석 임시 선점 — SeatService.holdSeat
- [Must] ✅ 좌석 판매 확정 — SeatService.soldSeat
- [Must] ✅ 좌석 복원 — SeatService.releaseSeat
- [Should] ✅ 좌석 가격 조정 (ADMIN) — SeatAdminService.updateSeatPrice

### 4. API 엔드포인트 (SeatController + SeatAdminController 분리)
- [Must] ✅ GET /api/seats/schedules/{scheduleId} - 좌석 목록 조회
- [Must] ✅ PATCH /api/seats/{seatId}/hold - 좌석 임시 선점
- [Must] ✅ PATCH /api/seats/{seatId}/sold - 좌석 판매 확정
- [Must] ✅ PATCH /api/seats/{seatId}/release - 좌석 복원
- [Should] ✅ PATCH /api/seats/{seatId}/price - 좌석 가격 조정 (ADMIN)

### 5. Global 인프라 (concert-service)
- ✅ BaseEntity, ApiResponse, DomainException, DomainExceptionCode, GlobalExceptionHandler
- ✅ V1__create_concert_tables.sql (venues, venue_seats, concerts, concert_schedules, seats)
- ✅ MapStruct 매퍼 (VenueMapper, VenueSeatMapper, ConcertMapper, ConcertScheduleMapper, SeatMapper)

---

## 사용자 User ✅ 구현 완료

### 인증 방식
- Spring Security + Redis Session (세션 기반 인증)

### 1. Entity
- User (users 테이블) — BaseEntity 상속 (createdDate, updatedDate)
- Gender enum: MALE, FEMALE (global/enums)
- UserRole enum: USER, ADMIN (global/enums)
- UserStatus enum: ACTIVE, DELETED (global/enums)

### 2. Repository 작성
- UserRepository — findByEmail, existsByEmail

### 3. Service 구현
- [Must] ✅ 회원가입 (이메일 중복검사, BCrypt 암호화) — AuthService.signUp
- [Must] ✅ 로그인 (Redis Session 발급) — AuthService.login
- [Must] ✅ 로그아웃 (세션 무효화) — AuthService.logout
- [Must] ✅ 내 정보 조회 (세션 기반) — AuthService.getMyInfo

### 4. API 엔드포인트
- [Must] ✅ POST /api/auth/signup - 회원가입
- [Must] ✅ POST /api/auth/login - 로그인
- [Must] ✅ GET /api/auth/logout - 로그아웃
- [Must] ✅ GET /api/auth/me - 내 정보 조회

### 5. Global 인프라
- ✅ BaseEntity (createdDate, updatedDate 자동 관리)
- ✅ ApiResponse<T> (ok, fail 정적 팩토리)
- ✅ DomainException + DomainExceptionCode (enum 별도 관리)
- ✅ GlobalExceptionHandler (@RestControllerAdvice)
- ✅ SecurityConfig (CSRF 비활성화, 세션 기반, BCrypt)
- ✅ SessionConfig (@EnableRedisHttpSession)
- ✅ CustomUserDetails / CustomUserDetailsService

### 6. DB 마이그레이션
- ✅ V1__create_users_table.sql (db/migration/)

---

## 예약 Reservation ✅ 구현 완료

### 1. Entity
- Reservation (reservations 테이블) — BaseEntity 상속
- ReservationSeat (reservation_seats 테이블) — BaseEntity 상속
- ReservationStatus enum: HOLDING, ORDERED, EXPIRED, CANCELLED (global/enums)
- 필드 레벨 @Setter: status

### 2. Repository 작성
- ✅ ReservationRepository — findAllByUserId
- ✅ ReservationSeatRepository — findAllByReservationId

### 3. Service 구현
- [Must] ✅ 좌석 선택 예약 (임시 홀드, concert-service RestClient 연동) — ReservationService.createReservation
- [Must] ✅ 예약 내역 조회 — ReservationService.getReservations

### 4. API 엔드포인트 (ReservationController)
- [Must] ✅ POST /api/reservations - 좌석 선택 예약
- [Must] ✅ GET /api/reservations - 나의 예약 내역 조회

### 5. Global 인프라 (order-service)
- ✅ BaseEntity, ApiResponse, DomainException, DomainExceptionCode, GlobalExceptionHandler
- ✅ RestClientConfig
- ✅ MapStruct 매퍼 (ReservationMapper)

---

## 주문 Order ✅ 구현 완료

### 1. Entity
- Order (orders 테이블) — BaseEntity 상속
- OrderItem (order_items 테이블) — createdDate 직접 관리
- OrderStatus enum: PENDING_PAYMENT, COMPLETED (global/enums)
- OrderItemStatus enum: ORDERED, CANCEL_REQUESTED, CANCELLED, REFUND_REQUESTED, REFUNDED (global/enums)
- 필드 레벨 @Setter: Order.status, OrderItem.status
- Order 추가 필드: discountAmount (Long, nullable), couponUserId (Long, nullable)

### 2. Repository 작성
- ✅ OrderRepository — findAllByUserId
- ✅ OrderItemRepository — findAllByOrderId

### 3. Service 구현
- [Must] ✅ 주문 생성 (예약 기반, 상태: PENDING_PAYMENT) — OrderService.createOrder
- [Must] ✅ 주문 내역 조회 — OrderService.getOrders
- [Should] ✅ 취소 요청 (고객, 전체/부분) — OrderService.cancelRequest
- [Should] ✅ 취소 승인 (ADMIN) — OrderService.cancelApprove
- [Should] ✅ 환불 요청 (취소 승인된 항목 대상) — OrderService.refundRequest
- [Should] ✅ 환불 승인 (ADMIN) — OrderService.refundApprove

### 4. API 엔드포인트 (OrderController)
- [Must] ✅ POST /api/orders - 주문 생성
- [Must] ✅ GET /api/orders - 나의 주문 내역 조회
- [Should] ✅ POST /api/orders/{orderId}/cancel-request - 취소 요청
- [Should] ✅ POST /api/orders/{orderId}/cancel-approve - 취소 승인 (ADMIN)
- [Should] ✅ POST /api/orders/{orderId}/refund-request - 환불 요청
- [Should] ✅ POST /api/orders/{orderId}/refund-approve - 환불 승인 (ADMIN)

---

## 쿠폰 Coupon ✅ 구현 완료

### 1. Entity
- Coupon (coupons 테이블) — BaseEntity 상속
- CouponUser (coupon_users 테이블) — BaseEntity 상속
- CouponType enum: PERCENTAGE, FIXED_AMOUNT (global/enums)
- CouponUserStatus enum: ISSUED, USED (global/enums)
- Coupon 메서드: validate(), validateForIssuance(), calculateDiscount(), incrementIssuedCount()
- CouponUser 메서드: use()

### 2. Repository 작성
- ✅ CouponRepository
- ✅ CouponUserRepository — findByCouponIdAndUserId, findByCode

### 3. Service 구현
- [Should] ✅ 쿠폰 생성 (ADMIN) — CouponService.createCoupon
- ✅ 쿠폰 목록 조회 (페이징) — CouponService.getCoupons
- ✅ 쿠폰 상세 조회 — CouponService.getCoupon
- [Should] ✅ 쿠폰 발급 (사용자, 유효기간/수량/중복 검증) — CouponService.issueCoupon

### 4. API 엔드포인트 (CouponController)
- [Should] ✅ POST /api/coupons - 쿠폰 생성 (ADMIN, `@PreAuthorize("hasRole('ADMIN')")`)
- ✅ GET /api/coupons - 쿠폰 목록 조회 (페이징)
- ✅ GET /api/coupons/{couponId} - 쿠폰 상세 조회
- [Should] ✅ POST /api/coupons/issue - 쿠폰 발급 (사용자)

### 5. 주문 연동
- Order 엔티티에 `discountAmount` (쿠폰 할인 금액), `couponUserId` (사용된 쿠폰 발급 ID) 필드 추가
- OrderCreateRequest에 `couponCode` (String, nullable) 필드 추가
- OrderResponse에 `discountAmount` 필드 추가

---

## 결제 Payment ✅ 구현 완료

### 1. Entity
- Payment (payments 테이블) — BaseEntity 상속
- PaymentRefund (payment_refunds 테이블) — BaseEntity 상속
- PaymentStatus enum: PENDING, COMPLETED, FAILED, PARTIALLY_REFUNDED, REFUNDED (global/enums)
- RefundStatus enum: REQUESTED, COMPLETED (global/enums)
- RefundType enum: FULL, PARTIAL (global/enums)
- 필드 레벨 @Setter: paymentKey, method, status, refundedAmount (Payment), status, processedDate (PaymentRefund)
- Payment 추가 필드: idempotencyKey (NOT NULL, UNIQUE), orderNumber 제거, paymentKey nullable

### 2. Repository 작성
- ✅ PaymentRepository
- ✅ PaymentRefundRepository

### 3. Service 구현 (PaymentService + PaymentProcessService + PaymentRefundService + PaymentAdminService 분리)

**PaymentService** — 결제 준비/승인 오케스트레이션
- [Must] ✅ 결제 준비 — 주문 검증 + 중복 체크 + 주문번호 채번 + orderId/orderNumber/amount 반환
- [Must] ✅ 결제 승인 — 토스 인증 완료 후 confirm 처리
- 결제 준비 (preparePayment):
  - 주문 존재 여부 검증 (OpenFeign -> order-service)
  - 중복 결제 검증 (DB - orderId 기준)
  - 주문번호 채번: O{orderId}{UUID 8자리}
  - PaymentPrepareResponse (orderId, orderNumber, amount) 반환
- 결제 승인 (confirmPayment):
  1. 중복 결제 검증 (DB - orderId 기준)
  2. 주문 조회 + 금액 검증 (OpenFeign -> order-service)
  3. Payment PENDING 상태로 DB 저장 (orderNumber: 채번 주문번호, paymentKey: 토스에서 발급한 값)
  4. 토스 결제 승인 (OpenFeign -> TossPaymentsClient)
  5. 성공 시 PAYMENT_COMPLETED / 실패 시 PAYMENT_FAILED 이벤트 발행 (Kafka)
  6. Kafka "payment-completed" 이벤트 발행 (concert/order 서비스용)
  7. 응답 반환

**PaymentProcessService** — DB 쓰기 + 외부 호출 + 이벤트 발행
- ✅ createPendingPayment — PENDING 상태 Payment 생성/저장
- ✅ confirmTossPayment — 토스 결제 승인 API 호출 (body only, Idempotency-Key 헤더 미사용)
- ✅ publishPaymentResult — Kafka "payment-result" 이벤트 발행
- ✅ createRefundRequest — PaymentRefund 생성/저장
- ✅ processRefundApproval — 환불 승인 처리 (PaymentRefund COMPLETED, Payment 환불 누적)
- ✅ findPayment / findRefund — 조회

**PaymentRefundService** — 환불 요청 (사용자)
- [Should] ✅ 환불 요청 (COMPLETED/PARTIALLY_REFUNDED 상태 검증, 금액 검증, PaymentRefund 생성, OrderItem 상태 REFUND_REQUESTED 변경 - OpenFeign)

**PaymentAdminService** — 환불 승인 (ADMIN)
- [Should] ✅ 환불 승인 (ADMIN, 토스 환불 -> DB 처리 -> OrderItem 상태 REFUNDED 변경 - OpenFeign -> Kafka "payment-refunded" 이벤트 발행)

### 4. API 엔드포인트 (PaymentController + PaymentAdminController + TossWebhookController 분리)
- [Must] ✅ POST /api/payments/prepare/{orderId} - 결제 준비 (주문 검증 + 주문번호 채번 + orderId/orderNumber/amount 반환)
- [Must] ✅ POST /api/payments/confirm - 결제 승인 (body: paymentKey/orderNumber/orderId/amount)
- [Should] ✅ POST /api/payments/refund - 환불 요청 (body: paymentId/orderItemId/type/refundAmount/reason)
- [Should] ✅ POST /api/payments/refund/approve - 환불 승인 (ADMIN, PaymentAdminController, body: paymentId/refundId)
- [Must] ✅ POST /api/webhook/toss - 토스 웹훅 수신 (PAYMENT_STATUS_CHANGED)

### 5. Kafka 이벤트 아키텍처

**토픽 정의 (KafkaProducerConfig)**
- `payment-result` — 토스 결제 승인 결과 -> payment-service 자체 Consumer가 Payment 상태 변경 (COMPLETED/FAILED)
- `payment-completed` — 결제 완료 -> concert-service(좌석 SOLD), order-service(주문 COMPLETED) 상태 변경
- `payment-refunded` — 환불 완료 -> concert-service(좌석 AVAILABLE) 상태 변경

**이벤트 클래스**
- PaymentResultEvent — 내부 상태 변경용 (eventType, paymentId, orderId, paymentKey, method)
- PaymentCompletedEvent — 외부 서비스 알림용 (orderId, paymentKey, totalAmount, seatIds)
- RefundCompletedEvent — 환불 알림용 (orderId, seatIds)

**Consumer**
- PaymentResultConsumer (payment-service) — payment-result 토픽 소비, PENDING -> COMPLETED/FAILED 상태 변경
- PaymentEventConsumer (concert-service) — payment-completed 토픽 소비, 좌석 SOLD 변경
- PaymentEventConsumer (order-service) — payment-completed 토픽 소비, 주문 COMPLETED / 예약 ORDERED 변경
- RefundEventConsumer (concert-service) — payment-refunded 토픽 소비, 좌석 AVAILABLE 복원

### 6. 외부 연동

**토스페이먼츠 (OpenFeign + Webhook)**
- TossPaymentsClient — @FeignClient(url = "https://api.tosspayments.com")
- TossFeignConfig — RequestInterceptor (Basic auth 헤더)
- POST /v1/payments/confirm — 결제 승인 (body: paymentKey, orderId, amount)
- POST /v1/payments/{paymentKey}/cancel — 결제 취소 (환불)
- TossWebhookController — POST /api/webhook/toss (PAYMENT_STATUS_CHANGED 수신)
- TossWebhookRequest — 웹훅 페이로드 DTO (eventType, data{paymentKey, orderId(=orderNumber), status})

**order-service (OpenFeign)**
- OrderServiceClient — @FeignClient(name = "order-service")
- GET /api/internal/orders/{orderId} — 주문 정보 조회

### 7. Global 인프라 (payment-service)
- ✅ BaseEntity, ApiResponse, DomainException, DomainExceptionCode, GlobalExceptionHandler
- ✅ V1__create_payment_tables.sql (payments, payment_refunds)
- ✅ MapStruct 매퍼 (PaymentMapper)
- ✅ KafkaProducerConfig (StringSerializer)
- ✅ KafkaConsumerConfig (StringDeserializer, AckMode.MANUAL_IMMEDIATE)
- ✅ PaymentEventPublisher (ObjectMapper 직렬화, whenComplete 콜백 로깅)
- ✅ PaymentEventPublisher (ObjectMapper 직렬화, whenComplete 콜백 로깅)