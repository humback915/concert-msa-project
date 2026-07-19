package com.concert.msa.project.global.event;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.concert.msa.project.domain.order.entity.Order;
import com.concert.msa.project.domain.order.repository.OrderRepository;
import com.concert.msa.project.domain.reservation.repository.ReservationRepository;
import com.concert.msa.project.global.enums.OrderStatus;
import com.concert.msa.project.global.enums.ReservationStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentEventConsumer {

    private final OrderRepository orderRepository;
    private final ReservationRepository reservationRepository;
    private final ObjectMapper objectMapper;

    @Transactional
    @KafkaListener(topics = "payment-completed", groupId = "order-service")
    public void handlePaymentCompleted(ConsumerRecord<String, String> record, Acknowledgment acknowledgment) {
        try {
            PaymentCompletedEvent event = objectMapper.readValue(record.value(), PaymentCompletedEvent.class);
            log.info("[PaymentEventConsumer] 결제 완료 이벤트 수신: orderId={}", event.getOrderId());

            Order order = orderRepository.findById(event.getOrderId()).orElse(null);
            if (order == null) {
                log.warn("[PaymentEventConsumer] 주문을 찾을 수 없습니다: orderId={}", event.getOrderId());
                acknowledgment.acknowledge();
                return;
            }

            // Order 상태: PENDING_PAYMENT -> COMPLETED
            order.setStatus(OrderStatus.COMPLETED);

            // Reservation 상태: HOLDING -> ORDERED
            reservationRepository.findById(order.getReservationId())
                    .ifPresent(reservation -> reservation.setStatus(ReservationStatus.ORDERED));

            log.info("[PaymentEventConsumer] 주문/예약 상태 변경 완료: orderId={}", event.getOrderId());
            acknowledgment.acknowledge();
        } catch (JsonProcessingException e) {
            log.error("[PaymentEventConsumer] 이벤트 역직렬화 실패", e);
            acknowledgment.acknowledge();
        }
    }
}