# Project Memory

## 핵심 결정사항

### Undertow 사용 이유
Tomcat 대신 Undertow를 웹 서버로 사용. 모든 서비스에서 `spring-boot-starter-tomcat`을 exclude하고 `spring-boot-starter-undertow`를 명시적으로 추가한다.

### 세션 기반 인증
JWT 대신 Redis-backed HTTP Session을 사용. `@EnableRedisHttpSession`으로 전 서비스가 동일한 Redis를 공유하여 SSO(Single Sign-On) 구현. Java 직렬화(`RedisSerializer.java()`) 사용.

### Kafka 수동 커밋
`AckMode.MANUAL_IMMEDIATE` + `enable-auto-commit: false`. 결제 이벤트의 안정적 처리를 위해 수동 커밋 사용. 모든 Kafka 리스너는 `@Transactional`로 DB 작업과 원자성을 보장하고, `acknowledgment.acknowledge()`를 try-catch 블록에서 호출한다.

### DB 스키마 관리
`ddl-auto: none` — Hibernate 자동 스키마 생성을 사용하지 않음. 스키마는 `docker/init-{service}/01_init.sql` 파일로 관리한다.

## 서비스별 특이점

### concert-service
- **가장 복잡한 도메인 모델**: concerts, categories (계층형), schedules, venues, venue seats (템플릿), seats (인스턴스)
- **VenueSeat vs Seat 구분**: `VenueSeat`은 공연장의 좌석 템플릿(섹션, 행, 번호), `Seat`은 특정 스케줄에 생성된 실제 좌석 인스턴스(가격, 상태 관리)
- 스케줄 생성 시 공연장의 VenueSeat 템플릿으로부터 Seat 인스턴스를 자동 생성
- **동시성 제어**: 좌석 점유 시 Redis 분산 락(`seat:lock:{seatId}`, 5초 TTL) + DB 비관적 락(`PESSIMISTIC_WRITE`) 2층 방어

### order-service
- **QueryDSL 사용**: 복잡한 주문 조회 쿼리에 활용. `querydsl-jpa:5.1.0:jakarta` + annotation processor 설정 필요
- **이중 만료 처리**: Redis Keyspace Notification(`ReservationExpireListener`) + @Scheduled 백업(`ReservationExpireScheduler`). Redis 이벤트 누락 대비
- **예약 설정**: `reservation.hold-minutes` (5분), `expire-key-prefix` (`reservation:expire:`), `expire-schedule-rate` (30000ms)
- **RestClient 사용**: concert-service와 통신 시 Spring 6 기본 `RestClient` 사용 (`RestClientConfig`에서 설정)

### payment-service
- **Spring Cloud BOM 필요**: `spring-cloud-dependencies:2023.0.5` BOM import 필수 (OpenFeign 의존성)
- **Toss Payments 연동**: Basic Auth (Base64 인코딩 `{secretKey}:`), 테스트 키 사용 (`test_ck_*`, `test_sk_*`)
- **orderNumber**: Toss API의 orderId로 사용. 형식 `O{orderId}{UUID8}` (예: `O123abc45def`)
- **PaymentService / PaymentRefundService 역할 분리**: 결제 준비·승인은 `PaymentService`, 환불은 `PaymentRefundService`에서 처리
- **3개 Kafka 토픽 발행**: `payment-completed`, `payment-refunded`, `payment-result`

### user-service
- **가장 단순한 서비스**: 회원가입/로그인/로그아웃 + 세션 기반 인증
- Kafka 사용하지 않음
- 서비스 간 호출 없음
- 테스트 없음

## 프론트엔드 주의사항

- **타임존**: 백엔드 Docker 컨테이너는 UTC로 동작. `expiredDate` 등 날짜 문자열에 타임존 정보가 없으므로 프론트엔드에서 `'Z'` 접미사를 붙여 UTC로 파싱해야 함 (`useReservationTimer.ts`의 `parseUtcDate()`)
- **좌석 hold 중복 방지**: 백엔드의 `POST /api/reservations/hold`는 reservation_seats에 항상 append하고 중복 체크 없음. 프론트엔드에서 `heldSeatIds` ref로 이미 hold된 좌석을 추적하여 API 재호출 방지
- **이탈 시 좌석 release**: `SeatSelectPage` 언마운트 또는 `beforeunload` 시 `PATCH /api/seats/:seatId/release` 호출. 주문 페이지 이동 시에는 `navigatingToOrder` ref로 release 건너뜀
- **2단계 좌석 선택 UI**: 구역도(VenueMap) → 좌석 상세(SeatMap) 2단계 플로우. VenueMap은 공연장 시각적 배치도(VIP 전체→R/S/A 중앙→B/C 좌우). 전체 좌석 데이터를 client-side에서 구역별 필터링. `selectedSection` state로 단계 전환 (`null` = 구역도, `'VIP'` 등 = 좌석 상세). 기존 HOLDING 예약 복원 시 해당 구역으로 자동 진입
- **MySQL 한글 인코딩**: Docker exec 시 `--default-character-set=utf8mb4` 필수
- **Toss 클라이언트 키**: 환경변수 `VITE_TOSS_CLIENT_KEY`로 주입 (`.env` 파일)

## 인프라 주의사항

- **Redis 포트**: 외부 `6380` (호스트) → 내부 `6379` (컨테이너). Docker Compose에서 포트 매핑 주의
- **Kafka KRaft 모드**: Zookeeper 없음. 내부 통신은 `msa-kafka:29092`, 외부는 `localhost:9092`
- **MySQL 포트**: user(3306), concert(3308), order(3309), payment(3310). 모두 root/root
- **Redis Keyspace Notification**: `--notify-keyspace-events Ex` 옵션 필수. 이 설정 없으면 예약 만료 감지가 작동하지 않음
- **Docker 내부 서비스 URL**: `msa-concert-service:8082` (order→concert), `msa-order-service:8083` (payment→order)

## Toss Payments 연동

- Toss API에서 사용하는 `orderId`는 프로젝트의 `orderNumber`에 해당 (혼동 주의)
- 테스트 환경에서는 Toss 테스트 키 사용 (`toss.client-key`, `toss.secret-key`)
- 인증: `Authorization: Basic {Base64(secretKey:)}` — 콜론 뒤에 비밀번호 없음
- 웹훅: `POST /api/webhook/toss` — `PAYMENT_STATUS_CHANGED` 이벤트 처리