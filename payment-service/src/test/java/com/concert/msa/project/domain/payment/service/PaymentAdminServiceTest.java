package com.concert.msa.project.domain.payment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.concert.msa.project.domain.payment.dto.response.PaymentRefundResponse;
import com.concert.msa.project.domain.payment.entity.Payment;
import com.concert.msa.project.domain.payment.entity.PaymentRefund;
import com.concert.msa.project.domain.payment.mapper.PaymentMapper;
import com.concert.msa.project.global.enums.PaymentStatus;
import com.concert.msa.project.global.enums.RefundStatus;
import com.concert.msa.project.global.enums.RefundType;
import com.concert.msa.project.global.event.PaymentEventPublisher;
import com.concert.msa.project.global.exception.DomainException;
import com.concert.msa.project.global.external.client.OrderServiceClient;
import com.concert.msa.project.global.external.dto.OrderInfoResponse;
import com.concert.msa.project.global.external.toss.TossCancelRequest;
import com.concert.msa.project.global.external.toss.TossPaymentsClient;
import com.concert.msa.project.global.response.ApiResponse;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class PaymentAdminServiceTest {

    @InjectMocks
    private PaymentAdminService paymentAdminService;

    @Mock
    private PaymentProcessService paymentProcessService;

    @Mock
    private PaymentMapper paymentMapper;

    @Mock
    private TossPaymentsClient tossPaymentsClient;

    @Mock
    private OrderServiceClient orderServiceClient;

    @Mock
    private PaymentEventPublisher paymentEventPublisher;

    private Payment testPayment;
    private PaymentRefund testRefund;

    @BeforeEach
    void setUp() {
        testPayment = Payment.builder()
                .orderId(1L)
                .orderNumber("ORDER-001")
                .paymentKey("toss_pk_123")
                .totalAmount(100000L)
                .refundedAmount(0L)
                .status(PaymentStatus.COMPLETED)
                .build();
        ReflectionTestUtils.setField(testPayment, "id", 1L);

        testRefund = PaymentRefund.builder()
                .payment(testPayment)
                .orderItemId(10L)
                .type(RefundType.FULL)
                .refundAmount(100000L)
                .reason("단순 변심")
                .status(RefundStatus.REQUESTED)
                .requestedDate(LocalDateTime.now())
                .build();
        ReflectionTestUtils.setField(testRefund, "id", 1L);
    }

    @Test
    @DisplayName("유효한 환불 요청을 승인하면 토스 환불 처리 후 성공 응답을 반환한다")
    void approveRefund_should_succeed_when_validRefundRequest() {
        // Given
        PaymentRefundResponse expectedResponse = PaymentRefundResponse.builder()
                .refundId(1L)
                .paymentId(1L)
                .orderItemId(10L)
                .type(RefundType.FULL)
                .refundAmount(100000L)
                .reason("단순 변심")
                .status(RefundStatus.COMPLETED)
                .build();

        OrderInfoResponse orderInfo = new OrderInfoResponse();
        ReflectionTestUtils.setField(orderInfo, "seatIds", List.of(10L));

        ApiResponse<OrderInfoResponse> orderApiResponse = ApiResponse.<OrderInfoResponse>builder()
                .data(orderInfo)
                .build();

        when(paymentProcessService.findPayment(1L)).thenReturn(testPayment);
        when(paymentProcessService.findRefund(1L)).thenReturn(testRefund);
        when(orderServiceClient.getOrderInfo(1L)).thenReturn(orderApiResponse);
        when(paymentMapper.toRefundResponse(testRefund)).thenReturn(expectedResponse);

        // When
        PaymentRefundResponse result = paymentAdminService.approveRefund(1L, 1L);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getRefundId()).isEqualTo(1L);
        assertThat(result.getRefundAmount()).isEqualTo(100000L);
        assertThat(result.getStatus()).isEqualTo(RefundStatus.COMPLETED);

        verify(paymentProcessService).findPayment(1L);
        verify(paymentProcessService).findRefund(1L);
        verify(tossPaymentsClient).cancelPayment(eq("toss_pk_123"), any(TossCancelRequest.class));
        verify(paymentProcessService).processRefundApproval(testPayment, testRefund);
        verify(orderServiceClient).updateOrderItemRefunded(1L, 10L);
    }

    @Test
    @DisplayName("결제 완료 상태가 아닌 결제에 환불 승인을 시도하면 REFUND_NOT_REQUESTED 예외가 발생한다")
    void approveRefund_should_throwException_when_paymentNotCompleted() {
        // Given
        testPayment.setStatus(PaymentStatus.PENDING);

        when(paymentProcessService.findPayment(1L)).thenReturn(testPayment);

        // When & Then
        DomainException exception = assertThrows(DomainException.class,
                () -> paymentAdminService.approveRefund(1L, 1L));

        assertThat(exception.getCode()).isEqualTo("REFUND_NOT_REQUESTED");

        verify(paymentProcessService).findPayment(1L);
        verify(tossPaymentsClient, never()).cancelPayment(anyString(), any(TossCancelRequest.class));
    }

    @Test
    @DisplayName("환불 요청 상태가 아닌 환불에 승인을 시도하면 REFUND_NOT_REQUESTED 예외가 발생한다")
    void approveRefund_should_throwException_when_refundNotRequested() {
        // Given
        testRefund.setStatus(RefundStatus.COMPLETED);

        when(paymentProcessService.findPayment(1L)).thenReturn(testPayment);
        when(paymentProcessService.findRefund(1L)).thenReturn(testRefund);

        // When & Then
        DomainException exception = assertThrows(DomainException.class,
                () -> paymentAdminService.approveRefund(1L, 1L));

        assertThat(exception.getCode()).isEqualTo("REFUND_NOT_REQUESTED");

        verify(paymentProcessService).findPayment(1L);
        verify(paymentProcessService).findRefund(1L);
        verify(tossPaymentsClient, never()).cancelPayment(anyString(), any(TossCancelRequest.class));
    }
}
