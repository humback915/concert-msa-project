package com.concert.msa.project.domain.order.service;

import com.concert.msa.project.domain.order.dto.response.OrderInfoResponse;
import com.concert.msa.project.domain.order.entity.Order;
import com.concert.msa.project.domain.order.entity.OrderItem;
import com.concert.msa.project.domain.order.repository.OrderItemRepository;
import com.concert.msa.project.domain.order.repository.OrderRepository;
import com.concert.msa.project.global.enums.OrderItemStatus;
import com.concert.msa.project.global.exception.DomainException;
import com.concert.msa.project.global.exception.DomainExceptionCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderInternalService {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;

    @Transactional(readOnly = true)
    public OrderInfoResponse getOrderInfo(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_ORDER));

        return OrderInfoResponse.builder()
                .orderId(order.getId())
                .totalAmount(order.getTotalAmount())
                .status(order.getStatus().name())
                .seatIds(order.getOrderItems().stream()
                        .map(OrderItem::getSeatId)
                        .toList())
                .build();
    }

    @Transactional
    public void updateOrderItemRefundRequested(Long orderId, Long orderItemId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_ORDER));

        if (orderItemId != null) {
            // 부분 환불: 특정 OrderItem만 변경
            OrderItem orderItem = orderItemRepository.findById(orderItemId)
                    .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_ORDER_ITEM));
            orderItem.setStatus(OrderItemStatus.REFUND_REQUESTED);
            log.info("[OrderInternalService] OrderItem 환불 요청 상태 변경: orderItemId={}", orderItemId);
        }
        else {
            // 전체 환불: 해당 주문의 모든 OrderItem 변경
            order.getOrderItems().forEach(item -> item.setStatus(OrderItemStatus.REFUND_REQUESTED));
            log.info("[OrderInternalService] 전체 OrderItem 환불 요청 상태 변경: orderId={}", orderId);
        }
    }

    @Transactional
    public void updateOrderItemRefunded(Long orderId, Long orderItemId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_ORDER));

        if (orderItemId != null) {
            OrderItem orderItem = orderItemRepository.findById(orderItemId)
                    .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_ORDER_ITEM));
            orderItem.setStatus(OrderItemStatus.REFUNDED);
            log.info("[OrderInternalService] OrderItem 환불 완료 상태 변경: orderItemId={}", orderItemId);
        }
        else {
            order.getOrderItems().forEach(item -> item.setStatus(OrderItemStatus.REFUNDED));
            log.info("[OrderInternalService] 전체 OrderItem 환불 완료 상태 변경: orderId={}", orderId);
        }
    }
}