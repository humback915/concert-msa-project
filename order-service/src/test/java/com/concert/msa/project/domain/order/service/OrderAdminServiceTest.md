# OrderAdminServiceTest - 테스트 케이스 정리

## 테스트 대상

- **클래스**: `OrderAdminService`
- **메서드**: `cancelApprove(Long orderId, OrderCancelRequest)`
- **테스트 방식**: Mockito 단위 테스트 (`@ExtendWith(MockitoExtension.class)`)

## Mock 의존성

| Mock 객체 | 역할 |
|-----------|------|
| `OrderRepository` | 주문 조회 (비관적 잠금) |
| `OrderMapper` | Entity → Response 변환 |

## 테스트 케이스

### 1. 성공 - 취소 요청된 주문 항목 승인

| 항목 | 내용 |
|------|------|
| **메서드명** | `cancelApprove_should_changeStatusToCancelled_when_validRequest` |
| **시나리오** | COMPLETED 상태 주문의 CANCEL_REQUESTED 항목에 대해 취소 승인 |
| **Given** | orderId=1 (COMPLETED), orderItemId=1 (CANCEL_REQUESTED) |
| **When** | `cancelApprove(1L, cancelRequest)` 호출 |
| **Then** | OrderResponse 반환, 해당 OrderItem 상태가 CANCELLED로 변경 |
| **검증** | orderRepository.findByIdForUpdate, orderMapper.toResponse 호출 확인 |

### 2. 실패 - 결제 완료 상태가 아닌 주문

| 항목 | 내용 |
|------|------|
| **메서드명** | `cancelApprove_should_throwException_when_orderNotCompleted` |
| **시나리오** | PENDING_PAYMENT 상태 주문에 취소 승인 시도 |
| **Given** | orderId=1 (PENDING_PAYMENT) |
| **When** | `cancelApprove(1L, cancelRequest)` 호출 |
| **Then** | `DomainException` 발생, code="ORDER_NOT_COMPLETED" |
| **검증** | orderRepository.findByIdForUpdate 호출됨 |

### 3. 실패 - 취소 요청 상태가 아닌 항목

| 항목 | 내용 |
|------|------|
| **메서드명** | `cancelApprove_should_throwException_when_itemNotCancelRequested` |
| **시나리오** | COMPLETED 상태 주문이지만, 항목 상태가 ORDERED(취소 요청 전)인 경우 |
| **Given** | orderId=1 (COMPLETED), orderItemId=1 (ORDERED) |
| **When** | `cancelApprove(1L, cancelRequest)` 호출 |
| **Then** | `DomainException` 발생, code="ORDER_ITEM_NOT_ORDERED" |
| **검증** | orderRepository.findByIdForUpdate 호출됨 |
