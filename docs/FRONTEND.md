# 프론트엔드 구현 계획

## 기술 스택

| 항목 | 선택 | 이유 |
|------|------|------|
| Framework | React 18 + Vite | 좌석 맵 인터랙션에 적합, SSR 불필요 (세션 기반 인증) |
| Language | TypeScript | 백엔드 API 응답과 타입 계약 |
| Routing | React Router v6 | SPA 클라이언트 라우팅 |
| Server State | TanStack Query | API 캐싱, 좌석 상태 polling, 자동 갱신 |
| HTTP | Axios | `withCredentials: true`로 세션 쿠키 자동 전송 |
| Style | Tailwind CSS | 좌석 그리드 구성 용이, 빠른 UI 개발 |
| Payment | @tosspayments/tosspayments-sdk | Toss 결제창 공식 SDK |

## 디렉토리 구조

```
concert-front/
├── index.html
├── vite.config.ts
├── tsconfig.json
├── tailwind.config.js
├── package.json
│
├── public/
│
└── src/
    ├── main.tsx
    ├── App.tsx                          # 라우터 설정
    │
    ├── api/                             # API 클라이언트
    │   ├── client.ts                    # Axios 인스턴스 (baseURL, withCredentials)
    │   ├── auth.api.ts                  # POST /api/auth/signup, login, GET logout, me
    │   ├── concert.api.ts               # GET /api/concerts, schedules, seats
    │   ├── order.api.ts                 # POST /api/reservations/hold, /api/orders
    │   └── payment.api.ts              # POST /api/payments/prepare, confirm
    │
    ├── types/                           # 타입 정의 (백엔드 DTO 대응)
    │   ├── common.ts                    # ApiResponse<T>, 페이지네이션
    │   ├── auth.ts                      # SignUpRequest, LoginRequest, LoginResponse
    │   ├── concert.ts                   # ConcertResponse, ScheduleResponse, SeatResponse
    │   ├── order.ts                     # ReservationHoldRequest, OrderCreateRequest, OrderResponse
    │   └── payment.ts                   # PaymentPrepareResponse, PaymentConfirmRequest
    │
    ├── features/                        # 도메인별 페이지 + 컴포넌트
    │   ├── auth/
    │   │   ├── LoginPage.tsx
    │   │   ├── SignUpPage.tsx
    │   │   └── components/
    │   │       ├── LoginForm.tsx
    │   │       └── SignUpForm.tsx
    │   │
    │   ├── concert/
    │   │   ├── ConcertListPage.tsx
    │   │   ├── ConcertDetailPage.tsx
    │   │   └── components/
    │   │       ├── ConcertCard.tsx
    │   │       └── ScheduleList.tsx
    │   │
    │   ├── seat/
    │   │   ├── SeatSelectPage.tsx
    │   │   └── components/
    │   │       ├── VenueMap.tsx          # 1단계: 구역도 (구역 선택)
    │   │       ├── SeatMap.tsx           # 2단계: 좌석 맵 그리드
    │   │       ├── SeatItem.tsx          # 개별 좌석 (상태별 색상)
    │   │       ├── SeatLegend.tsx        # 범례 (AVAILABLE/HELD/SOLD)
    │   │       └── SelectedSeatList.tsx  # 선택된 좌석 목록 + 합계
    │   │
    │   ├── order/
    │   │   ├── OrderCreatePage.tsx
    │   │   ├── OrderListPage.tsx
    │   │   └── components/
    │   │       ├── OrderSummary.tsx
    │   │       └── OrderCard.tsx
    │   │
    │   └── payment/
    │       ├── PaymentPage.tsx           # Toss 결제창 호출
    │       ├── PaymentSuccessPage.tsx    # 결제 성공 콜백
    │       └── PaymentFailPage.tsx       # 결제 실패 콜백
    │
    ├── hooks/
    │   ├── useAuth.ts                   # 로그인 상태, me 조회
    │   ├── useSeats.ts                  # 좌석 조회 + polling (refetchInterval)
    │   └── useReservationTimer.ts       # 5분 TTL 카운트다운
    │
    ├── components/                      # 공통 컴포넌트
    │   ├── Layout.tsx                   # Header + Outlet
    │   ├── Header.tsx                   # 네비게이션, 로그인 상태
    │   ├── ProtectedRoute.tsx           # 인증 가드 (미로그인 → /login)
    │   └── Loading.tsx
    │
    └── utils/
        └── format.ts                    # 날짜, 금액 포맷 (원 단위)
```

## 라우팅

| Path | Page | Auth | Description |
|------|------|------|-------------|
| `/` | ConcertListPage | No | 콘서트 목록 |
| `/login` | LoginPage | No | 로그인 |
| `/signup` | SignUpPage | No | 회원가입 |
| `/concerts/:concertId` | ConcertDetailPage | No | 콘서트 상세 + 스케줄 선택 |
| `/seats/:scheduleId` | SeatSelectPage | Yes | 좌석 선택 + 예약 hold |
| `/orders/new` | OrderCreatePage | Yes | 주문 생성 (예약 → 주문) |
| `/orders` | OrderListPage | Yes | 내 주문 목록 |
| `/payments/:orderId` | PaymentPage | Yes | Toss 결제창 호출 |
| `/payments/success` | PaymentSuccessPage | Yes | 결제 성공 콜백 |
| `/payments/fail` | PaymentFailPage | Yes | 결제 실패 콜백 |

## 페이지별 구현 명세

### 1. ConcertListPage

- `GET /api/concerts` 호출 → 콘서트 카드 목록 렌더링
- ConcertCard: 콘서트명, 공연장명, 카테고리, 상태
- 카드 클릭 → `/concerts/:concertId`

### 2. ConcertDetailPage

- `GET /api/concerts/:concertId/schedules` 호출 → 스케줄 목록 렌더링
- ScheduleList: 공연일시, 예약 시작/종료, 잔여 좌석 상태
- 스케줄 선택 → `/seats/:scheduleId`

### 3. SeatSelectPage (핵심) — 2단계 좌석 선택

**1단계: 구역도 (VenueMap)**
- `GET /api/seats/schedules/:scheduleId` 호출 → 전체 좌석 데이터를 client-side에서 구역별 집계
- 공연장 시각적 배치도: VIP(전체 너비) → R/S/A(중앙) → B/C(좌우 분리)
- 구역별 블록 표시: 구역명, 가격, 잔여석/총좌석
- 잔여석 0인 구역은 비활성화(회색), 있는 구역은 클릭 가능(파란색)
- 기존 HOLDING 예약이 있으면 해당 구역으로 자동 진입
- 구역 클릭 → 2단계 좌석 상세로 전환

**2단계: 좌석 상세 (SeatMap)**
- 선택한 구역의 좌석만 필터링하여 SeatMap에 전달
- "← 구역 선택으로" 버튼으로 1단계 복귀
- SeatLegend는 2단계에서만 표시
- **TanStack Query polling**: `refetchInterval: 3000` (3초 간격 좌석 상태 갱신)
- 좌석 상태별 색상:
  - `AVAILABLE` → 파란색 (선택 가능)
  - `TEMPORARILY_HELD` → 노란색 (다른 사용자 점유)
  - `SOLD` → 회색 (판매 완료)
  - 내가 선택한 좌석 → 초록색 (진한)
  - 내가 점유 후 선택 해제한 좌석 → 연초록색 (재선택 가능)
- **좌석 hold 중복 방지**: `heldSeatIds` ref로 이미 hold된 좌석 추적, API 재호출 방지
- 좌석 클릭 → `POST /api/reservations/hold` (body: `{ scheduleId, seatId }`)
- 기존 예약 복원: 페이지 마운트 시 `GET /api/reservations/schedules/:scheduleId`로 기존 HOLDING 예약이 있으면 상태 복원
- SelectedSeatList: 선택된 좌석 목록, 개별 가격, 합계, 개별 취소 버튼 (양쪽 단계에서 모두 표시)
- `useReservationTimer`: 5분 카운트다운 표시 (만료 시 경고 + "다시 선택" 버튼)
- **이탈 시 좌석 release**: 페이지 이탈(뒤로가기, 브라우저 닫기) 시 `PATCH /api/seats/:seatId/release` 호출하여 좌석 즉시 해제 (주문 페이지 이동 시에는 유지)
- "주문하기" 버튼 → `/orders/new`

### 4. OrderCreatePage

- `GET /api/reservations/schedules/:scheduleId`로 현재 예약 조회
- 예약 정보 요약 (좌석 목록, 합계 금액)
- 쿠폰 입력 (optional): 쿠폰 코드 입력 필드
- "결제하기" 버튼 → `POST /api/orders` (body: `{ reservationId, couponCode }`)
- 주문 생성 성공 → `/payments/:orderId`

### 5. PaymentPage

- `POST /api/payments/prepare/:orderId` → orderNumber, amount 수신
- Toss Payments SDK 초기화:
  ```
  tossPayments.requestPayment('카드', {
    amount,
    orderId: orderNumber,
    orderName: '콘서트 티켓',
    successUrl: '/payments/success',
    failUrl: '/payments/fail'
  })
  ```
- 사용자가 Toss 결제창에서 결제 진행

### 6. PaymentSuccessPage

- URL query params: `paymentKey`, `orderId` (=orderNumber), `amount`
- `POST /api/payments/confirm` (body: `{ paymentKey, orderNumber, orderId, amount }`)
- 성공 → 결제 완료 안내 + "주문 내역 보기" 링크
- 실패 → 에러 메시지 표시

### 7. PaymentFailPage

- URL query params: `code`, `message`
- 실패 사유 표시 + "다시 시도" 또는 "주문 목록" 링크

### 8. OrderListPage

- `GET /api/orders` 호출 → 주문 카드 목록 (페이지네이션)
- OrderCard: 주문일시, 좌석 목록, 금액, 상태
- 취소 요청 버튼 (COMPLETED 상태일 때): `POST /api/orders/:orderId/cancel-request`

## Vite Proxy 설정

```ts
// vite.config.ts
export default defineConfig({
  server: {
    port: 3000,
    proxy: {
      '/api/auth':               'http://localhost:8081',
      '/api/concerts':           'http://localhost:8082',
      '/api/concert-categories': 'http://localhost:8082',
      '/api/venues':             'http://localhost:8082',
      '/api/seats':              'http://localhost:8082',
      '/api/reservations':       'http://localhost:8083',
      '/api/orders':             'http://localhost:8083',
      '/api/coupons':            'http://localhost:8083',
      '/api/payments':           'http://localhost:8084',
    }
  }
})
```

## 구현 순서

### Phase 1 — 프로젝트 초기화 + 인증

- [x] Vite + React + TypeScript + Tailwind 프로젝트 생성
- [x] Axios 인스턴스 (withCredentials, ApiResponse 타입)
- [x] TanStack Query Provider 설정
- [x] React Router 라우팅 + Layout + Header
- [x] ProtectedRoute (useAuth 훅)
- [x] LoginPage / SignUpPage (폼 + API 연동)

### Phase 2 — 콘서트 + 스케줄 조회

- [x] ConcertListPage (콘서트 카드 목록)
- [x] ConcertDetailPage (스케줄 목록)
- [x] 타입 정의 (ConcertResponse, ScheduleResponse)

### Phase 3 — 좌석 선택 + 예약 (핵심)

- [x] SeatMap + SeatItem 컴포넌트 (그리드 렌더링)
- [x] 좌석 상태별 색상 + 클릭 이벤트
- [x] `POST /api/reservations/hold` 연동
- [x] TanStack Query polling (3초 간격)
- [x] useReservationTimer (5분 카운트다운)
- [x] SelectedSeatList (선택 좌석 + 합계)

### Phase 4 — 주문 + 결제

- [x] OrderCreatePage (예약 요약 + 쿠폰 적용 + 주문 생성)
- [x] PaymentPage (Toss SDK 연동)
- [x] PaymentSuccessPage (confirm API 호출)
- [x] PaymentFailPage (에러 표시)
- [x] OrderListPage (주문 내역 + 취소 요청)
