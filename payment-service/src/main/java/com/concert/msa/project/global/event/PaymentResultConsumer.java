package com.concert.msa.project.global.event;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.concert.msa.project.domain.payment.entity.Payment;
import com.concert.msa.project.domain.payment.repository.PaymentRepository;
import com.concert.msa.project.global.config.KafkaProducerConfig;
import com.concert.msa.project.global.enums.PaymentStatus;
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
public class PaymentResultConsumer {

    private final PaymentRepository paymentRepository;
    private final ObjectMapper objectMapper;

    @Transactional
    @KafkaListener(topics = KafkaProducerConfig.PAYMENT_RESULT_TOPIC, groupId = "payment-service")
    public void consume(ConsumerRecord<String, String> record, Acknowledgment acknowledgment) {
        try {
            PaymentResultEvent event = objectMapper.readValue(record.value(), PaymentResultEvent.class);

            log.info("[PaymentResultConsumer] 결제 결과 이벤트 수신: type={}, paymentId={}, orderId={}",
                    event.getEventType(), event.getPaymentId(), event.getOrderId());

            Payment payment = paymentRepository.findById(event.getPaymentId())
                    .orElse(null);

            if (payment == null) {
                log.warn("[PaymentResultConsumer] Payment를 찾을 수 없습니다: paymentId={}", event.getPaymentId());
                acknowledgment.acknowledge();
                return;
            }

            switch (event.getEventType()) {
                case PAYMENT_COMPLETED -> {
                    payment.setMethod(event.getMethod());
                    payment.setStatus(PaymentStatus.COMPLETED);
                    log.info("[PaymentResultConsumer] 결제 완료 처리: paymentId={}, orderId={}", payment.getId(), event.getOrderId());
                }
                case PAYMENT_FAILED -> {
                    payment.setStatus(PaymentStatus.FAILED);
                    log.info("[PaymentResultConsumer] 결제 실패 처리: paymentId={}, orderId={}", payment.getId(), event.getOrderId());
                }
            }

            acknowledgment.acknowledge();
        } catch (JsonProcessingException e) {
            log.error("[PaymentResultConsumer] 이벤트 역직렬화 실패", e);
            acknowledgment.acknowledge();
        }
    }
}