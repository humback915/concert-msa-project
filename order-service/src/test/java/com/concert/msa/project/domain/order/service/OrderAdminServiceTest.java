package com.concert.msa.project.domain.order.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.concert.msa.project.domain.order.dto.request.OrderCancelRequest;
import com.concert.msa.project.domain.order.dto.response.OrderResponse;
import com.concert.msa.project.domain.order.entity.Order;
import com.concert.msa.project.domain.order.entity.OrderItem;
import com.concert.msa.project.domain.order.mapper.OrderMapper;
import com.concert.msa.project.domain.order.repository.OrderRepository;
import com.concert.msa.project.global.enums.OrderItemStatus;
import com.concert.msa.project.global.enums.OrderStatus;
import com.concert.msa.project.global.exception.DomainException;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class OrderAdminServiceTest {

    @InjectMocks
    private OrderAdminService orderAdminService;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private OrderMapper orderMapper;

    private Order testOrder;
    private OrderItem testOrderItem;

    @BeforeEach
    void setUp() {
        testOrder = Order.builder()
                .userId(1L)
                .reservationId(1L)
                .totalAmount(100000L)
                .status(OrderStatus.COMPLETED)
                .build();
        ReflectionTestUtils.setField(testOrder, "id", 1L);

        testOrderItem = OrderItem.builder()
                .order(testOrder)
                .seatId(10L)
                .price(100000L)
                .status(OrderItemStatus.CANCEL_REQUESTED)
                .build();
        ReflectionTestUtils.setField(testOrderItem, "id", 1L);

        testOrder.getOrderItems().add(testOrderItem);
    }

    @Test
    @DisplayName("취소 요청된 주문 항목을 승인하면 항목 상태가 CANCELLED로 변경된다")
    void cancelApprove_should_changeStatusToCancelled_when_validRequest() {
        // Given
        OrderCancelRequest cancelRequest = new OrderCancelRequest();
        ReflectionTestUtils.setField(cancelRequest, "orderItemIds", List.of(1L));

        OrderResponse expectedResponse = OrderResponse.builder()
                .orderId(1L)
                .userId(1L)
                .totalAmount(100000L)
                .status(OrderStatus.COMPLETED)
                .build();

        when(orderRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(testOrder));
        when(orderMapper.toResponse(testOrder)).thenReturn(expectedResponse);

        // When
        OrderResponse result = orderAdminService.cancelApprove(1L, cancelRequest);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getOrderId()).isEqualTo(1L);
        assertThat(testOrderItem.getStatus()).isEqualTo(OrderItemStatus.CANCELLED);

        verify(orderRepository).findByIdForUpdate(1L);
        verify(orderMapper).toResponse(testOrder);
    }

    @Test
    @DisplayName("결제 완료 상태가 아닌 주문에 취소 승인을 시도하면 ORDER_NOT_COMPLETED 예외가 발생한다")
    void cancelApprove_should_throwException_when_orderNotCompleted() {
        // Given
        testOrder.setStatus(OrderStatus.PENDING_PAYMENT);

        OrderCancelRequest cancelRequest = new OrderCancelRequest();
        ReflectionTestUtils.setField(cancelRequest, "orderItemIds", List.of(1L));

        when(orderRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(testOrder));

        // When & Then
        DomainException exception = assertThrows(DomainException.class, () -> {
            orderAdminService.cancelApprove(1L, cancelRequest);
        });

        assertThat(exception.getCode()).isEqualTo("ORDER_NOT_COMPLETED");

        verify(orderRepository).findByIdForUpdate(1L);
    }

    @Test
    @DisplayName("취소 요청 상태가 아닌 항목에 취소 승인을 시도하면 ORDER_ITEM_NOT_ORDERED 예외가 발생한다")
    void cancelApprove_should_throwException_when_itemNotCancelRequested() {
        // Given
        testOrderItem.setStatus(OrderItemStatus.ORDERED);

        OrderCancelRequest cancelRequest = new OrderCancelRequest();
        ReflectionTestUtils.setField(cancelRequest, "orderItemIds", List.of(1L));

        when(orderRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(testOrder));

        // When & Then
        DomainException exception = assertThrows(DomainException.class, () -> {
            orderAdminService.cancelApprove(1L, cancelRequest);
        });

        assertThat(exception.getCode()).isEqualTo("ORDER_ITEM_NOT_ORDERED");

        verify(orderRepository).findByIdForUpdate(1L);
    }
}
