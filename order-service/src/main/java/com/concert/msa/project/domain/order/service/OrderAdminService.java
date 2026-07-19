package com.concert.msa.project.domain.order.service;

import com.concert.msa.project.domain.order.dto.request.OrderCancelRequest;
import com.concert.msa.project.domain.order.dto.request.OrderRefundRequest;
import com.concert.msa.project.domain.order.dto.response.OrderResponse;
import com.concert.msa.project.domain.order.entity.Order;
import com.concert.msa.project.domain.order.mapper.OrderMapper;
import com.concert.msa.project.domain.order.repository.OrderRepository;
import com.concert.msa.project.domain.order.entity.OrderItem;
import com.concert.msa.project.global.enums.OrderItemStatus;
import com.concert.msa.project.global.enums.OrderStatus;
import com.concert.msa.project.global.exception.DomainException;
import com.concert.msa.project.global.exception.DomainExceptionCode;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OrderAdminService {

    // Repository
    private final OrderRepository orderRepository;

    // Mapper
    private final OrderMapper orderMapper;

    @Transactional
    public OrderResponse cancelApprove(Long orderId, OrderCancelRequest request) {
        Order order = findOrder(orderId);
        if (order.getStatus() != OrderStatus.COMPLETED) {
            throw new DomainException(DomainExceptionCode.ORDER_NOT_COMPLETED);
        }
        // 주문 항목 상태 변경(취소요청 -> 취소요청완료)
        return updateOrderItemStatus(order, request.getOrderItemIds(),
                OrderItemStatus.CANCEL_REQUESTED, OrderItemStatus.CANCELLED,
                DomainExceptionCode.ORDER_ITEM_NOT_ORDERED);
    }

    @Transactional
    public OrderResponse refundApprove(Long orderId, OrderRefundRequest request) {
        Order order = findOrder(orderId);
        if (order.getStatus() != OrderStatus.COMPLETED) {
            throw new DomainException(DomainExceptionCode.ORDER_NOT_COMPLETED);
        }
        // 주문 항목 상태 변경(취소요청완료 -> 환불완료)
        return updateOrderItemStatus(order, request.getOrderItemIds(),
                OrderItemStatus.REFUND_REQUESTED, OrderItemStatus.REFUNDED,
                DomainExceptionCode.ORDER_ITEM_NOT_CANCELLED);
    }

    private OrderResponse updateOrderItemStatus(Order order, List<Long> targetItemIds,
            OrderItemStatus expectedStatus, OrderItemStatus newStatus,
            DomainExceptionCode errorCode) {
        for (OrderItem item : order.getOrderItems()) {
            if (targetItemIds.contains(item.getId())) {
                if (item.getStatus() != expectedStatus) {
                    throw new DomainException(errorCode);
                }
                item.setStatus(newStatus);
            }
        }
        return orderMapper.toResponse(order);
    }

    private Order findOrder(Long orderId) {
        return orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_ORDER));
    }
}
