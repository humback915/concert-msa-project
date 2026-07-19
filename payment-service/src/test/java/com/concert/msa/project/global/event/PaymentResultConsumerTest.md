# PaymentResultConsumerTest 테스트 케이스

## 테스트 대상
- **클래스**: `PaymentResultConsumer`
- **주요 메서드**: `consume()` (Kafka `payment-result` 토픽 리스너)

---

## Kafka 이벤트 소비 (consume)

| # | 테스트명 | 조건 (Given) | 행위 (When) | 기대 결과 (Then) |
|---|---------|-------------|------------|-----------------|
| 1 | PAYMENT_COMPLETED 이벤트 → 결제 완료 처리 | PENDING Payment 존재, COMPLETED 이벤트 수신 | `consume(record, ack)` | status=COMPLETED, method="카드" 설정, acknowledge |
| 2 | PAYMENT_FAILED 이벤트 → 결제 실패 처리 | PENDING Payment 존재, FAILED 이벤트 수신 | `consume(record, ack)` | status=FAILED, acknowledge |
| 3 | 존재하지 않는 Payment → 무시 | paymentId=999 조회 결과 없음 | `consume(record, ack)` | Payment 상태 변경 없음, acknowledge |
| 4 | 잘못된 JSON → 역직렬화 실패 | 유효하지 않은 JSON 문자열 | `consume(record, ack)` | 예외 무시, acknowledge |
