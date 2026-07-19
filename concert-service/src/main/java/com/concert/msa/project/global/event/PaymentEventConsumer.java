package com.concert.msa.project.global.event;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.concert.msa.project.domain.seat.entity.Seat;
import com.concert.msa.project.domain.seat.repository.SeatRepository;
import com.concert.msa.project.global.enums.SeatStatus;
import java.util.List;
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

    private final SeatRepository seatRepository;
    private final ObjectMapper objectMapper;

    @Transactional
    @KafkaListener(topics = "payment-completed", groupId = "concert-service")
    public void handlePaymentCompleted(ConsumerRecord<String, String> record, Acknowledgment acknowledgment) {
        try {
            PaymentCompletedEvent event = objectMapper.readValue(record.value(), PaymentCompletedEvent.class);
            log.info("[PaymentEventConsumer] 결제 완료 이벤트 수신: orderId={}, seatIds={}", event.getOrderId(), event.getSeatIds());

            List<Seat> seats = seatRepository.findAllById(event.getSeatIds());
            seats.forEach(seat -> seat.setStatus(SeatStatus.SOLD));

            log.info("[PaymentEventConsumer] 좌석 상태 SOLD로 변경 완료: seatIds={}", event.getSeatIds());
            acknowledgment.acknowledge();
        } catch (JsonProcessingException e) {
            log.error("[PaymentEventConsumer] 이벤트 역직렬화 실패", e);
            acknowledgment.acknowledge();
        }
    }
}