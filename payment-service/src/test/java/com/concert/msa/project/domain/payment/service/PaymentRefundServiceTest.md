# PaymentRefundServiceTest 테스트 케이스

## 테스트 대상
- **클래스**: `PaymentRefundService`
- **주요 메서드**: `requestRefund()`

---

## 환불 요청 (requestRefund)

| # | 테스트명 | 조건 (Given) | 행위 (When) | 기대 결과 (Then) |
|---|---------|-------------|------------|-----------------|
| 1 | 유효한 전액 환불 요청 성공 | Payment COMPLETED, 환불금액=결제금액 | `requestRefund(paymentId, request)` | REQUESTED 상태의 환불 생성, order-service에 상태 변경 호출 |
| 2 | PENDING 상태 결제 → 환불 불가 | Payment PENDING | `requestRefund(paymentId, request)` | `REFUND_NOT_REQUESTED` 예외, 환불 미생성 |
| 3 | 환불 금액 초과 → 예외 | 기존 환불 80,000원, 추가 30,000원 요청 (잔여 20,000원 초과) | `requestRefund(paymentId, request)` | `REFUND_AMOUNT_EXCEEDED` 예외, 환불 미생성 |
| 4 | 부분 환불 상태에서 추가 환불 성공 | Payment PARTIALLY_REFUNDED, 기존 환불 60,000원, 추가 40,000원 요청 | `requestRefund(paymentId, request)` | REQUESTED 상태의 부분 환불 생성, order-service에 상태 변경 호출 |
