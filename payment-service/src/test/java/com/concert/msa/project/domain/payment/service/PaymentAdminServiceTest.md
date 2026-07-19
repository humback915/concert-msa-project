# PaymentAdminServiceTest - 테스트 케이스 정리

## 테스트 대상

- **클래스**: `PaymentAdminService`
- **메서드**: `approveRefund(Long paymentId, Long refundId)`
- **테스트 방식**: Mockito 단위 테스트 (`@ExtendWith(MockitoExtension.class)`)

## Mock 의존성

| Mock 객체 | 역할 |
|-----------|------|
| `PaymentProcessService` | Payment/PaymentRefund 조회 및 환불 승인 처리 |
| `PaymentMapper` | Entity → Response 변환 |
| `TossPaymentsClient` | 토스페이먼츠 환불 API 호출 |
| `OrderServiceClient` | order-service 주문 항목 상태 변경 (OpenFeign) |
| `PaymentEventPublisher` | Kafka 환불 완료 이벤트 발행 |

## 테스트 케이스

### 1. 성공 - 유효한 환불 요청 승인

| 항목 | 내용 |
|------|------|
| **메서드명** | `approveRefund_should_succeed_when_validRefundRequest` |
| **시나리오** | COMPLETED 상태 결제의 REQUESTED 상태 환불을 승인 |
| **Given** | paymentId=1 (COMPLETED, paymentKey="toss_pk_123"), refundId=1 (REQUESTED, FULL, 100,000원) |
| **When** | `approveRefund(1L, 1L)` 호출 |
| **Then** | PaymentRefundResponse 반환, refundId=1, status=COMPLETED, refundAmount=100,000 |
| **검증** | tossPaymentsClient.cancelPayment 호출, processRefundApproval 호출, orderServiceClient.updateOrderItemRefunded 호출 |

### 2. 실패 - 결제 완료 상태가 아닌 결제

| 항목 | 내용 |
|------|------|
| **메서드명** | `approveRefund_should_throwException_when_paymentNotCompleted` |
| **시나리오** | PENDING 상태 결제에 환불 승인 시도 |
| **Given** | paymentId=1 (PENDING) |
| **When** | `approveRefund(1L, 1L)` 호출 |
| **Then** | `DomainException` 발생, code="REFUND_NOT_REQUESTED" |
| **검증** | tossPaymentsClient.cancelPayment 호출되지 않음 |

### 3. 실패 - 환불 요청 상태가 아닌 환불

| 항목 | 내용 |
|------|------|
| **메서드명** | `approveRefund_should_throwException_when_refundNotRequested` |
| **시나리오** | 이미 COMPLETED 상태인 환불에 재승인 시도 |
| **Given** | paymentId=1 (COMPLETED), refundId=1 (COMPLETED) |
| **When** | `approveRefund(1L, 1L)` 호출 |
| **Then** | `DomainException` 발생, code="REFUND_NOT_REQUESTED" |
| **검증** | tossPaymentsClient.cancelPayment 호출되지 않음 |
