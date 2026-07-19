package com.concert.msa.project.global.event;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.concert.msa.project.global.config.KafkaProducerConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentEventPublisher {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    // payment status event
    public void publishPaymentResult(PaymentResultEvent event) {
        publish(KafkaProducerConfig.PAYMENT_RESULT_TOPIC, String.valueOf(event.getOrderId()), event);
    }

    // payment completed event
    public void publishPaymentCompleted(PaymentCompletedEvent event) {
        publish(KafkaProducerConfig.PAYMENT_COMPLETED_TOPIC, String.valueOf(event.getOrderId()), event);
    }

    // payment refund completed event
    public void publishRefundCompleted(RefundCompletedEvent event) {
        publish(KafkaProducerConfig.PAYMENT_REFUNDED_TOPIC, String.valueOf(event.getOrderId()), event);
    }

    private void publish(String topic, String key, Object event) {
        try {
            String payload = objectMapper.writeValueAsString(event);
            kafkaTemplate.send(topic, key, payload)
                    .whenComplete((result, ex) -> {
                        if (ex != null) {
                            log.error("[PaymentEventPublisher] Kafka 메시지 전송 실패: topic={}, key={}", topic, key, ex);
                            return;
                        }
                        log.info("[PaymentEventPublisher] Kafka 메시지 전송 성공: topic={}, partition={}, offset={}",
                                topic,
                                result.getRecordMetadata().partition(),
                                result.getRecordMetadata().offset());
                    });
        } catch (JsonProcessingException e) {
            log.error("[PaymentEventPublisher] 이벤트 직렬화 실패: topic={}, key={}", topic, key, e);
        }
    }
}
