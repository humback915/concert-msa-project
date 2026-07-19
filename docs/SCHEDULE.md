# 개발 일정

## 진행 현황 (7/5 기준)

### 완료된 작업

**user-service** ✅
- [x] 회원가입 / 로그인 / 로그아웃 / 내 정보 조회
- [x] Spring Security + Redis Session 인증
- [x] `/actuator/**` permitAll 설정 (Prometheus 메트릭 수집)

**concert-service** ✅
- [x] 공연장 / 좌석 템플릿 CRUD (ADMIN)
- [x] 콘서트 CRUD (ADMIN) + 목록 조회
- [x] 공연 카테고리 CRUD (ADMIN, 계층 구조 지원)
- [x] 회차 추가 (좌석 일괄 생성) + 목록 조회
- [x] 좌석 목록 조회 / 임시 선점 / 판매 확정 / 복원 API
- [x] 좌석 가격 조정 (ADMIN)
- [x] Kafka Consumer (payment-completed -> 좌석 SOLD, payment-refunded -> 좌석 AVAILABLE)
- [x] Spring Security + Redis 공유 세션 + @PreAuthorize 권한 검증

**order-service** ✅
- [x] 예약 생성 (좌석 선점, RestClient -> concert-service 연동)
- [x] 예약 만료 자동 처리 (Redis TTL + @Scheduled 백업)
- [x] 예약 내역 조회
- [x] 주문 생성 (Reservation 기반) / 주문 내역 조회
- [x] 취소 요청/승인, 환불 요청/승인
- [x] OrderInternalService / OrderInternalController (내부 API 분리)
- [x] Kafka Consumer (payment-completed -> 주문 COMPLETED, 예약 ORDERED)
- [x] 쿠폰 엔티티 / Repository / Service / Controller
- [x] 쿠폰 생성 (ADMIN, 할인율/할인금액, 유효기간, 발급수량)
- [x] 쿠폰 발급 (사용자, 중복/수량/유효기간 검증)
- [x] 주문 생성 시 쿠폰 적용 (할인 금액 반영)
- [x] Spring Security + Redis 공유 세션 + @PreAuthorize 권한 검증

**payment-service** ✅
- [x] Payments, PaymentRefunds 테이블 / 엔티티 / Repository
- [x] OpenFeign 설정 (order-service 통신, 토스페이먼츠 API)
- [x] 토스페이먼츠 결제 승인 (confirm API, FeignClient)
- [x] 중복 결제 검증 (DB 기반, orderId 기준)
- [x] 토스 웹훅 연동 (PAYMENT_STATUS_CHANGED - 만료/취소 처리)
- [x] 주문 조회 + 금액 검증 (OpenFeign -> order-service)
- [x] Payment 상태 머신 (PENDING -> COMPLETED/FAILED, Kafka 이벤트 기반)
- [x] 결제 완료 이벤트 발행 (Kafka -> concert/order 서비스)
- [x] 환불 요청 (부분/전체)
- [x] 환불 승인 (ADMIN, 토스 환불 + 좌석 복원 이벤트)
- [x] 서비스 분리 (PaymentService / PaymentProcessService / PaymentRefundService / PaymentAdminService)
- [x] Spring Security + Redis 공유 세션 + @PreAuthorize 권한 검증

**서비스 간 통신** ✅
- [x] order-service -> concert-service: RestClient
- [x] payment-service -> order-service: OpenFeign
- [x] payment-service -> 토스페이먼츠: OpenFeign (FeignClient + Basic auth)
- [x] 토스페이먼츠 -> payment-service: Webhook (결제 상태 변경 알림)
- [x] Kafka 이벤트 기반 비동기 통신 (payment -> concert/order 상태 변경)

**관리자 권한 검증** ✅
- [x] concert-service: Spring Security + Redis Session + @PreAuthorize (Admin 컨트롤러 6개)
- [x] order-service: SecurityConfig 추가, OrderAdminController + CouponController.createCoupon @PreAuthorize
- [x] payment-service: SecurityConfig 추가, PaymentAdminController @PreAuthorize

**모니터링** ✅
- [x] 4개 서비스 Actuator + Micrometer 의존성 및 설정
- [x] Prometheus 메트릭 수집 (5초 간격, 4개 서비스 타겟)
- [x] Grafana 대시보드 프로비저닝 (Up/Down, JVM Heap, HTTP 요청 수, 응답 시간)
- [x] Docker Compose에 Prometheus + Grafana 서비스 추가

**단위 테스트** ✅
- [x] ConcertAdminServiceTest (콘서트 생성 3케이스)
- [x] OrderAdminServiceTest (취소 승인 3케이스)
- [x] PaymentAdminServiceTest (환불 승인 3케이스)
- [x] PaymentServiceTest (결제 준비 3케이스 + 결제 승인 3케이스)
- [x] PaymentRefundServiceTest (환불 요청 4케이스)
- [x] PaymentResultConsumerTest (Kafka 이벤트 소비 4케이스)

**인프라 / DevOps** ✅
- [x] Docker Compose 전체 컨테이너화 (12개 컨테이너)
- [x] 서비스별 DB 초기화 SQL (docker-entrypoint-initdb.d)
- [x] SQL 마이그레이션 파일 통합 (서비스별 V1 단일 파일로 정리)
- [x] .gitignore 수정 (gradle-wrapper.jar 포함)
- [x] .gitattributes 추가 (gradlew LF 강제)

---

## 남은 작업

### 안정화
- [ ] 전체 플로우 통합 테스트 (좌석 선택 -> 예약 -> 주문 -> 결제)
- [ ] 예외 케이스 처리 보강 (만료, 실패, 중복 등)
- [ ] AOP 적용 (서비스 로깅, 성능 측정, 외부 API 래핑)
- [ ] 최종 점검 / PR 제출
