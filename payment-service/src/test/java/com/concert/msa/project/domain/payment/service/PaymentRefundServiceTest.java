package com.concert.msa.project.domain.payment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.concert.msa.project.domain.payment.dto.request.PaymentRefundRequest;
import com.concert.msa.project.domain.payment.dto.response.PaymentRefundResponse;
import com.concert.msa.project.domain.payment.entity.Payment;
import com.concert.msa.project.domain.payment.entity.PaymentRefund;
import com.concert.msa.project.domain.payment.mapper.PaymentMapper;
import com.concert.msa.project.global.enums.PaymentStatus;
import com.concert.msa.project.global.enums.RefundStatus;
import com.concert.msa.project.global.enums.RefundType;
import com.concert.msa.project.global.exception.DomainException;
import com.concert.msa.project.global.external.client.OrderServiceClient;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class PaymentRefundServiceTest {

    @InjectMocks
    private PaymentRefundService paymentRefundService;

    @Mock
    private PaymentMapper paymentMapper;

    @Mock
    private PaymentProcessService paymentProcessService;

    @Mock
    private OrderServiceClient orderServiceClient;

    private Payment completedPayment;

    @BeforeEach
    void setUp() {
        completedPayment = Payment.builder()
                .orderId(1L)
                .orderNumber("O1abcdef12")
                .paymentKey("toss_pk_123")
                .totalAmount(100000L)
                .refundedAmount(0L)
                .status(PaymentStatus.COMPLETED)
                .build();
        ReflectionTestUtils.setField(completedPayment, "id", 1L);
    }

    @Test
    @DisplayName("결제 완료 상태에서 유효한 금액으로 환불을 요청하면 환불 응답을 반환한다")
    void requestRefund_should_succeed_when_validRequest() {
        // Given
        Long paymentId = 1L;
        PaymentRefundRequest request = new PaymentRefundRequest();
        ReflectionTestUtils.setField(request, "paymentId", paymentId);
        ReflectionTestUtils.setField(request, "orderItemId", 10L);
        ReflectionTestUtils.setField(request, "type", RefundType.FULL);
        ReflectionTestUtils.setField(request, "refundAmount", 100000L);
        ReflectionTestUtils.setField(request, "reason", "단순 변심");

        PaymentRefund createdRefund = PaymentRefund.builder()
                .payment(completedPayment)
                .orderItemId(10L)
                .type(RefundType.FULL)
                .refundAmount(100000L)
                .reason("단순 변심")
                .status(RefundStatus.REQUESTED)
                .requestedDate(LocalDateTime.now())
                .build();
        ReflectionTestUtils.setField(createdRefund, "id", 1L);

        PaymentRefundResponse expectedResponse = PaymentRefundResponse.builder()
                .refundId(1L)
                .paymentId(1L)
                .orderItemId(10L)
                .type(RefundType.FULL)
                .refundAmount(100000L)
                .reason("단순 변심")
                .status(RefundStatus.REQUESTED)
                .build();

        when(paymentProcessService.findPayment(paymentId)).thenReturn(completedPayment);
        when(paymentProcessService.createRefundRequest(eq(completedPayment), any(PaymentRefundRequest.class)))
                .thenReturn(createdRefund);
        when(paymentMapper.toRefundResponse(createdRefund)).thenReturn(expectedResponse);

        // When
        PaymentRefundResponse result = paymentRefundService.requestRefund(paymentId, request);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getRefundId()).isEqualTo(1L);
        assertThat(result.getRefundAmount()).isEqualTo(100000L);
        assertThat(result.getStatus()).isEqualTo(RefundStatus.REQUESTED);

        verify(paymentProcessService).findPayment(paymentId);
        verify(paymentProcessService).createRefundRequest(eq(completedPayment), any(PaymentRefundRequest.class));
        verify(orderServiceClient).updateOrderItemRefundRequested(1L, 10L);
    }

    @Test
    @DisplayName("PENDING 상태의 결제에 환불을 요청하면 REFUND_NOT_REQUESTED 예외가 발생한다")
    void requestRefund_should_throwException_when_paymentNotRefundable() {
        // Given
        Long paymentId = 1L;
        completedPayment.setStatus(PaymentStatus.PENDING);

        PaymentRefundRequest request = new PaymentRefundRequest();
        ReflectionTestUtils.setField(request, "paymentId", paymentId);
        ReflectionTestUtils.setField(request, "refundAmount", 100000L);

        when(paymentProcessService.findPayment(paymentId)).thenReturn(completedPayment);

        // When & Then
        DomainException exception = assertThrows(DomainException.class, () -> {
            paymentRefundService.requestRefund(paymentId, request);
        });

        assertThat(exception.getCode()).isEqualTo("REFUND_NOT_REQUESTED");

        verify(paymentProcessService, never()).createRefundRequest(any(), any());
    }

    @Test
    @DisplayName("환불 금액이 잔여 금액을 초과하면 REFUND_AMOUNT_EXCEEDED 예외가 발생한다")
    void requestRefund_should_throwException_when_amountExceeded() {
        // Given
        Long paymentId = 1L;
        completedPayment.setRefundedAmount(80000L);

        PaymentRefundRequest request = new PaymentRefundRequest();
        ReflectionTestUtils.setField(request, "paymentId", paymentId);
        ReflectionTestUtils.setField(request, "refundAmount", 30000L);

        when(paymentProcessService.findPayment(paymentId)).thenReturn(completedPayment);

        // When & Then
        DomainException exception = assertThrows(DomainException.class, () -> {
            paymentRefundService.requestRefund(paymentId, request);
        });

        assertThat(exception.getCode()).isEqualTo("REFUND_AMOUNT_EXCEEDED");

        verify(paymentProcessService, never()).createRefundRequest(any(), any());
    }

    @Test
    @DisplayName("부분 환불된 상태에서 잔여 금액 이내로 추가 환불을 요청하면 성공한다")
    void requestRefund_should_succeed_when_partiallyRefundedAndValidAmount() {
        // Given
        Long paymentId = 1L;
        completedPayment.setStatus(PaymentStatus.PARTIALLY_REFUNDED);
        completedPayment.setRefundedAmount(60000L);

        PaymentRefundRequest request = new PaymentRefundRequest();
        ReflectionTestUtils.setField(request, "paymentId", paymentId);
        ReflectionTestUtils.setField(request, "orderItemId", 11L);
        ReflectionTestUtils.setField(request, "type", RefundType.PARTIAL);
        ReflectionTestUtils.setField(request, "refundAmount", 40000L);
        ReflectionTestUtils.setField(request, "reason", "부분 환불");

        PaymentRefund createdRefund = PaymentRefund.builder()
                .payment(completedPayment)
                .orderItemId(11L)
                .type(RefundType.PARTIAL)
                .refundAmount(40000L)
                .reason("부분 환불")
                .status(RefundStatus.REQUESTED)
                .requestedDate(LocalDateTime.now())
                .build();
        ReflectionTestUtils.setField(createdRefund, "id", 2L);

        PaymentRefundResponse expectedResponse = PaymentRefundResponse.builder()
                .refundId(2L)
                .paymentId(1L)
                .orderItemId(11L)
                .type(RefundType.PARTIAL)
                .refundAmount(40000L)
                .reason("부분 환불")
                .status(RefundStatus.REQUESTED)
                .build();

        when(paymentProcessService.findPayment(paymentId)).thenReturn(completedPayment);
        when(paymentProcessService.createRefundRequest(eq(completedPayment), any(PaymentRefundRequest.class)))
                .thenReturn(createdRefund);
        when(paymentMapper.toRefundResponse(createdRefund)).thenReturn(expectedResponse);

        // When
        PaymentRefundResponse result = paymentRefundService.requestRefund(paymentId, request);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getRefundAmount()).isEqualTo(40000L);
        assertThat(result.getType()).isEqualTo(RefundType.PARTIAL);

        verify(paymentProcessService).createRefundRequest(eq(completedPayment), any(PaymentRefundRequest.class));
        verify(orderServiceClient).updateOrderItemRefundRequested(1L, 11L);
    }
}
