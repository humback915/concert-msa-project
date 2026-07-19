package com.concert.msa.project.domain.order.service;

import com.concert.msa.project.domain.coupon.service.CouponApplyResult;
import com.concert.msa.project.domain.coupon.service.CouponService;
import com.concert.msa.project.domain.order.dto.request.OrderCancelRequest;
import com.concert.msa.project.domain.order.dto.request.OrderCreateRequest;
import com.concert.msa.project.domain.order.dto.request.OrderRefundRequest;
import com.concert.msa.project.domain.order.dto.response.OrderResponse;
import com.concert.msa.project.domain.order.entity.Order;
import com.concert.msa.project.domain.order.mapper.OrderMapper;
import com.concert.msa.project.domain.order.repository.OrderRepository;
import com.concert.msa.project.domain.order.entity.OrderItem;
import com.concert.msa.project.domain.reservation.entity.Reservation;
import com.concert.msa.project.domain.reservation.repository.ReservationRepository;
import com.concert.msa.project.domain.reservation.entity.ReservationSeat;
import com.concert.msa.project.domain.reservation.repository.ReservationSeatRepository;
import com.concert.msa.project.global.enums.OrderItemStatus;
import com.concert.msa.project.global.enums.OrderStatus;
import com.concert.msa.project.global.enums.ReservationStatus;
import com.concert.msa.project.global.exception.DomainException;
import com.concert.msa.project.global.exception.DomainExceptionCode;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OrderService {

    // Repository
    private final OrderRepository orderRepository;
    private final ReservationRepository reservationRepository;
    private final ReservationSeatRepository reservationSeatRepository;

    // Service
    private final CouponService couponService;

    // Mapper
    private final OrderMapper orderMapper;

    @Transactional
    public OrderResponse createOrder(Long userId, OrderCreateRequest request) {
        // 예약 find, status, expiredDate
        Reservation reservation = findValidReservation(request.getReservationId());

        // 예약 좌석들
        List<ReservationSeat> reservationSeats = reservationSeatRepository
                .findAllByReservationId(reservation.getId());

        long originalAmount = reservationSeats.stream()
                .mapToLong(ReservationSeat::getPrice)
                .sum();

        // 쿠폰 적용 (optional)
        Long discountAmount = null;
        Long couponUserId = null;
        if (request.getCouponCode() != null) {
            CouponApplyResult result = couponService.applyCoupon(
                    request.getCouponCode(), originalAmount);
            discountAmount = result.discountAmount();
            couponUserId = result.couponUserId();
        }

        long totalAmount = discountAmount != null
                ? originalAmount - discountAmount : originalAmount;

        // 주문 생성
        Order order = Order.builder()
                .userId(userId)
                .reservationId(reservation.getId())
                .totalAmount(totalAmount)
                .status(OrderStatus.PENDING_PAYMENT)
                .discountAmount(discountAmount)
                .couponUserId(couponUserId)
                .build();

        // 주문 항목 생성 + 연관관계 설정
        reservationSeats.forEach(rs -> order.getOrderItems().add(
                OrderItem.builder()
                        .order(order)
                        .seatId(rs.getSeatId())
                        .price(rs.getPrice())
                        .status(OrderItemStatus.ORDERED)
                        .build()));

        orderRepository.save(order);

        return orderMapper.toResponse(order);
    }

    @Transactional(readOnly = true)
    public Page<OrderResponse> getRecentOrders(Long userId, Pageable pageable) {
        Page<Order> orders = orderRepository.findRecentOrdersByUserId(userId, pageable);
        return orders.map(orderMapper::toResponse);
    }

    @Transactional
    public OrderResponse cancelRequest(Long orderId, OrderCancelRequest request) {
        // Lock
        Order order = findOrder(orderId);
        if (order.getStatus() != OrderStatus.COMPLETED) {
            throw new DomainException(DomainExceptionCode.ORDER_NOT_COMPLETED);
        }
        // 주문 항목 상태 변경(완료 -> 취소요청)
        return updateOrderItemStatus(order, request.getOrderItemIds(),
                OrderItemStatus.ORDERED, OrderItemStatus.CANCEL_REQUESTED,
                DomainExceptionCode.ORDER_ITEM_NOT_ORDERED);
    }

    @Transactional
    public OrderResponse refundRequest(Long orderId, OrderRefundRequest request) {
        // Lock
        Order order = findOrder(orderId);
        if (order.getStatus() != OrderStatus.COMPLETED) {
            throw new DomainException(DomainExceptionCode.ORDER_NOT_COMPLETED);
        }
        // 주문 항목 상태 변경(취소완료 -> 환불요청)
        return updateOrderItemStatus(order, request.getOrderItemIds(),
                OrderItemStatus.CANCELLED, OrderItemStatus.REFUND_REQUESTED,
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

    private Reservation findValidReservation(Long reservationId) {
        Reservation reservation = reservationRepository.findById(reservationId)
                .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_RESERVATION));

        if (reservation.getStatus() != ReservationStatus.HOLDING) {
            throw new DomainException(DomainExceptionCode.RESERVATION_NOT_HOLDING);
        }
        if (reservation.getExpiredDate().isBefore(LocalDateTime.now())) {
            throw new DomainException(DomainExceptionCode.RESERVATION_EXPIRED);
        }
        return reservation;
    }

    private Order findOrder(Long orderId) {
        return orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_ORDER));
    }
}
