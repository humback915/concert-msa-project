package com.concert.msa.project.global.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.concert.msa.project.domain.payment.entity.Payment;
import com.concert.msa.project.domain.payment.repository.PaymentRepository;
import com.concert.msa.project.global.enums.PaymentStatus;
import java.util.Optional;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class PaymentResultConsumerTest {

    @InjectMocks
    private PaymentResultConsumer paymentResultConsumer;

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private Acknowledgment acknowledgment;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private Payment pendingPayment;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(paymentResultConsumer, "objectMapper", objectMapper);

        pendingPayment = Payment.builder()
                .orderId(1L)
                .orderNumber("O1abcdef12")
                .paymentKey("toss_pk_123")
                .totalAmount(100000L)
                .refundedAmount(0L)
                .status(PaymentStatus.PENDING)
                .build();
        ReflectionTestUtils.setField(pendingPayment, "id", 1L);
    }

    @Test
    @DisplayName("PAYMENT_COMPLETED 이벤트를 수신하면 결제 상태를 COMPLETED로 변경하고 method를 설정한다")
    void consume_should_completePayment_when_paymentCompletedEvent() throws JsonProcessingException {
        // Given
        PaymentResultEvent event = PaymentResultEvent.builder()
                .eventType(PaymentResultEvent.EventType.PAYMENT_COMPLETED)
                .paymentId(1L)
                .orderId(1L)
                .paymentKey("toss_pk_123")
                .method("카드")
                .build();

        String eventJson = objectMapper.writeValueAsString(event);
        ConsumerRecord<String, String> record = new ConsumerRecord<>("payment-result", 0, 0, "key", eventJson);

        when(paymentRepository.findById(1L)).thenReturn(Optional.of(pendingPayment));

        // When
        paymentResultConsumer.consume(record, acknowledgment);

        // Then
        assertThat(pendingPayment.getStatus()).isEqualTo(PaymentStatus.COMPLETED);
        assertThat(pendingPayment.getMethod()).isEqualTo("카드");

        verify(paymentRepository).findById(1L);
        verify(acknowledgment).acknowledge();
    }

    @Test
    @DisplayName("PAYMENT_FAILED 이벤트를 수신하면 결제 상태를 FAILED로 변경한다")
    void consume_should_failPayment_when_paymentFailedEvent() throws JsonProcessingException {
        // Given
        PaymentResultEvent event = PaymentResultEvent.builder()
                .eventType(PaymentResultEvent.EventType.PAYMENT_FAILED)
                .paymentId(1L)
                .orderId(1L)
                .build();

        String eventJson = objectMapper.writeValueAsString(event);
        ConsumerRecord<String, String> record = new ConsumerRecord<>("payment-result", 0, 0, "key", eventJson);

        when(paymentRepository.findById(1L)).thenReturn(Optional.of(pendingPayment));

        // When
        paymentResultConsumer.consume(record, acknowledgment);

        // Then
        assertThat(pendingPayment.getStatus()).isEqualTo(PaymentStatus.FAILED);

        verify(paymentRepository).findById(1L);
        verify(acknowledgment).acknowledge();
    }

    @Test
    @DisplayName("존재하지 않는 Payment ID로 이벤트가 수신되면 무시하고 acknowledge 처리한다")
    void consume_should_skip_when_paymentNotFound() throws JsonProcessingException {
        // Given
        PaymentResultEvent event = PaymentResultEvent.builder()
                .eventType(PaymentResultEvent.EventType.PAYMENT_COMPLETED)
                .paymentId(999L)
                .orderId(1L)
                .build();

        String eventJson = objectMapper.writeValueAsString(event);
        ConsumerRecord<String, String> record = new ConsumerRecord<>("payment-result", 0, 0, "key", eventJson);

        when(paymentRepository.findById(999L)).thenReturn(Optional.empty());

        // When
        paymentResultConsumer.consume(record, acknowledgment);

        // Then
        verify(paymentRepository).findById(999L);
        verify(acknowledgment).acknowledge();
    }

    @Test
    @DisplayName("잘못된 JSON 형식의 이벤트가 수신되면 역직렬화 실패 후 acknowledge 처리한다")
    void consume_should_acknowledge_when_invalidJson() {
        // Given
        String invalidJson = "{ invalid json }";
        ConsumerRecord<String, String> record = new ConsumerRecord<>("payment-result", 0, 0, "key", invalidJson);

        // When
        paymentResultConsumer.consume(record, acknowledgment);

        // Then
        verify(acknowledgment).acknowledge();
    }
}
