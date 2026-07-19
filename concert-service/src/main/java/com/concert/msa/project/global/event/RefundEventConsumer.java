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
public class RefundEventConsumer {

    private final SeatRepository seatRepository;
    private final ObjectMapper objectMapper;

    @Transactional
    @KafkaListener(topics = "payment-refunded", groupId = "concert-service")
    public void handleRefundCompleted(ConsumerRecord<String, String> record, Acknowledgment acknowledgment) {
        try {
            RefundCompletedEvent event = objectMapper.readValue(record.value(), RefundCompletedEvent.class);
            log.info("[RefundEventConsumer] 환불 완료 이벤트 수신: orderId={}, seatIds={}", event.getOrderId(), event.getSeatIds());

            List<Seat> seats = seatRepository.findAllById(event.getSeatIds());
            seats.forEach(seat -> seat.setStatus(SeatStatus.AVAILABLE));

            log.info("[RefundEventConsumer] 좌석 상태 AVAILABLE로 변경 완료: seatIds={}", event.getSeatIds());
            acknowledgment.acknowledge();
        } catch (JsonProcessingException e) {
            log.error("[RefundEventConsumer] 이벤트 역직렬화 실패", e);
            acknowledgment.acknowledge();
        }
    }
}