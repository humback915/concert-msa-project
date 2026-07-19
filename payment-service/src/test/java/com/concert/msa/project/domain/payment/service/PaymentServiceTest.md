# PaymentServiceTest 테스트 케이스

## 테스트 대상
- **클래스**: `PaymentService`
- **주요 메서드**: `preparePayment()`, `confirmPayment()`

---

## 결제 준비 (preparePayment)

| # | 테스트명 | 조건 (Given) | 행위 (When) | 기대 결과 (Then) |
|---|---------|-------------|------------|-----------------|
| 1 | 유효한 주문 ID로 결제 준비 성공 | 주문 존재, 미결제 상태 | `preparePayment(orderId)` | 주문번호(`O{orderId}...`)와 금액이 포함된 응답 반환 |
| 2 | 이미 결제된 주문 → 중복 예외 | 해당 orderId로 이미 Payment 존재 | `preparePayment(orderId)` | `DUPLICATE_PAYMENT` 예외 발생 |
| 3 | 존재하지 않는 주문 → 예외 | order-service 응답 data=null | `preparePayment(orderId)` | `ORDER_NOT_FOUND` 예외 발생 |

## 결제 승인 (confirmPayment)

| # | 테스트명 | 조건 (Given) | 행위 (When) | 기대 결과 (Then) |
|---|---------|-------------|------------|-----------------|
| 4 | 토스 결제 승인 성공 | 주문 존재, 금액 일치, 토스 승인 성공 | `confirmPayment(request)` | PENDING Payment 생성, `PAYMENT_COMPLETED` 이벤트 발행, `payment-completed` 이벤트 발행 |
| 5 | 토스 결제 승인 실패 → 실패 이벤트 발행 | 토스 승인 API 예외 발생 | `confirmPayment(request)` | `PAYMENT_FAILED` 이벤트 발행, `PAYMENT_CONFIRM_FAILED` 예외, `payment-completed` 이벤트 미발행 |
| 6 | 결제 금액 불일치 → 예외 | 요청 금액 ≠ 주문 금액 | `confirmPayment(request)` | `PAYMENT_AMOUNT_MISMATCH` 예외, Payment 미생성 |
