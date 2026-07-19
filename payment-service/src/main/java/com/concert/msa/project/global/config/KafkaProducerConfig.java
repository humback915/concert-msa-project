package com.concert.msa.project.global.config;

import java.util.HashMap;
import java.util.Map;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;

@Configuration
public class KafkaProducerConfig {

    // 토스 결제 승인 결과 -> payment-service 자체 Consumer가 Payment 상태 변경 (COMPLETED/FAILED)
    public static final String PAYMENT_RESULT_TOPIC = "payment-result";
    // 결제 완료 -> concert-service(좌석 SOLD), order-service(주문 COMPLETED) 상태 변경
    public static final String PAYMENT_COMPLETED_TOPIC = "payment-completed";
    // 환불 완료 -> concert-service(좌석 AVAILABLE) 상태 변경
    public static final String PAYMENT_REFUNDED_TOPIC = "payment-refunded";

    @Value("${spring.kafka.bootstrap-servers}")
    private String bootstrapServers;

    @Bean
    public ProducerFactory<String, String> producerFactory() {
        Map<String, Object> config = new HashMap<>();
        config.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        config.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        config.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        return new DefaultKafkaProducerFactory<>(config);
    }

    @Bean
    public KafkaTemplate<String, String> kafkaTemplate() {
        return new KafkaTemplate<>(producerFactory());
    }
}