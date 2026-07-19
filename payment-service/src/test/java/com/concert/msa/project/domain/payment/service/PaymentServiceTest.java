package com.concert.msa.project.domain.payment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.concert.msa.project.domain.payment.dto.request.PaymentConfirmRequest;
import com.concert.msa.project.domain.payment.dto.response.PaymentPrepareResponse;
import com.concert.msa.project.domain.payment.dto.response.PaymentResponse;
import com.concert.msa.project.domain.payment.entity.Payment;
import com.concert.msa.project.domain.payment.mapper.PaymentMapper;
import com.concert.msa.project.domain.payment.repository.PaymentRepository;
import com.concert.msa.project.global.enums.PaymentStatus;
import com.concert.msa.project.global.event.PaymentCompletedEvent;
import com.concert.msa.project.global.event.PaymentEventPublisher;
import com.concert.msa.project.global.event.PaymentResultEvent;
import com.concert.msa.project.global.exception.DomainException;
import com.concert.msa.project.global.external.client.OrderServiceClient;
import com.concert.msa.project.global.external.dto.OrderInfoResponse;
import com.concert.msa.project.global.external.toss.TossConfirmRequest;
import com.concert.msa.project.global.external.toss.TossConfirmResponse;
import com.concert.msa.project.global.response.ApiResponse;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @InjectMocks
    private PaymentService paymentService;

    @Mock
    private PaymentMapper paymentMapper;

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private OrderServiceClient orderServiceClient;

    @Mock
    private PaymentEventPublisher paymentEventPublisher;

    @Mock
    private PaymentProcessService paymentProcessService;

    private OrderInfoResponse orderInfo;
    private ApiResponse<OrderInfoResponse> orderApiResponse;

    @BeforeEach
    void setUp() {
        orderInfo = new OrderInfoResponse();
        ReflectionTestUtils.setField(orderInfo, "orderId", 1L);
        ReflectionTestUtils.setField(orderInfo, "totalAmount", 100000L);
        ReflectionTestUtils.setField(orderInfo, "status", "PENDING_PAYMENT");
        ReflectionTestUtils.setField(orderInfo, "seatIds", List.of(10L, 11L));

        orderApiResponse = ApiResponse.<OrderInfoResponse>builder()
                .data(orderInfo)
                .build();
    }

    @Nested
    @DisplayName("결제 준비 (preparePayment)")
    class PreparePayment {

        @Test
        @DisplayName("유효한 주문 ID로 결제를 준비하면 주문번호와 금액이 포함된 응답을 반환한다")
        void preparePayment_should_returnResponse_when_validOrderId() {
            // Given
            Long orderId = 1L;

            when(orderServiceClient.getOrderInfo(orderId)).thenReturn(orderApiResponse);
            when(paymentRepository.findByOrderId(orderId)).thenReturn(Optional.empty());

            // When
            PaymentPrepareResponse result = paymentService.preparePayment(orderId);

            // Then
            assertThat(result).isNotNull();
            assertThat(result.getOrderId()).isEqualTo(orderId);
            assertThat(result.getAmount()).isEqualTo(100000L);
            assertThat(result.getOrderNumber()).startsWith("O1");

            verify(orderServiceClient).getOrderInfo(orderId);
            verify(paymentRepository).findByOrderId(orderId);
        }

        @Test
        @DisplayName("이미 결제된 주문에 결제 준비를 시도하면 DUPLICATE_PAYMENT 예외가 발생한다")
        void preparePayment_should_throwException_when_duplicatePayment() {
            // Given
            Long orderId = 1L;
            Payment existingPayment = Payment.builder()
                    .orderId(orderId)
                    .orderNumber("O1abc")
                    .paymentKey("pk_existing")
                    .totalAmount(100000L)
                    .status(PaymentStatus.COMPLETED)
                    .build();

            when(orderServiceClient.getOrderInfo(orderId)).thenReturn(orderApiResponse);
            when(paymentRepository.findByOrderId(orderId)).thenReturn(Optional.of(existingPayment));

            // When & Then
            DomainException exception = assertThrows(DomainException.class, () -> {
                paymentService.preparePayment(orderId);
            });

            assertThat(exception.getCode()).isEqualTo("DUPLICATE_PAYMENT");
        }

        @Test
        @DisplayName("존재하지 않는 주문 ID로 결제 준비를 시도하면 ORDER_NOT_FOUND 예외가 발생한다")
        void preparePayment_should_throwException_when_orderNotFound() {
            // Given
            Long orderId = 999L;
            ApiResponse<OrderInfoResponse> emptyResponse = ApiResponse.<OrderInfoResponse>builder()
                    .data(null)
                    .build();

            when(orderServiceClient.getOrderInfo(orderId)).thenReturn(emptyResponse);

            // When & Then
            DomainException exception = assertThrows(DomainException.class, () -> {
                paymentService.preparePayment(orderId);
            });

            assertThat(exception.getCode()).isEqualTo("ORDER_NOT_FOUND");
        }
    }

    @Nested
    @DisplayName("결제 승인 (confirmPayment)")
    class ConfirmPayment {

        private PaymentConfirmRequest confirmRequest;
        private Payment pendingPayment;

        @BeforeEach
        void setUp() {
            confirmRequest = new PaymentConfirmRequest();
            ReflectionTestUtils.setField(confirmRequest, "paymentKey", "toss_pk_123");
            ReflectionTestUtils.setField(confirmRequest, "orderNumber", "O1abcdef12");
            ReflectionTestUtils.setField(confirmRequest, "orderId", 1L);
            ReflectionTestUtils.setField(confirmRequest, "amount", 100000L);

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
        @DisplayName("토스 결제 승인이 성공하면 결제 완료 이벤트를 발행하고 응답을 반환한다")
        void confirmPayment_should_succeed_when_tossApproved() {
            // Given
            TossConfirmResponse tossResponse = new TossConfirmResponse();
            ReflectionTestUtils.setField(tossResponse, "paymentKey", "toss_pk_123");
            ReflectionTestUtils.setField(tossResponse, "method", "카드");
            ReflectionTestUtils.setField(tossResponse, "totalAmount", 100000L);
            ReflectionTestUtils.setField(tossResponse, "status", "DONE");

            PaymentResponse expectedResponse = PaymentResponse.builder()
                    .paymentId(1L)
                    .orderId(1L)
                    .paymentKey("toss_pk_123")
                    .totalAmount(100000L)
                    .refundedAmount(0L)
                    .method("카드")
                    .status(PaymentStatus.PENDING)
                    .build();

            when(paymentRepository.findByOrderId(1L)).thenReturn(Optional.empty());
            when(orderServiceClient.getOrderInfo(1L)).thenReturn(orderApiResponse);
            when(paymentProcessService.createPendingPayment(1L, "O1abcdef12", 100000L, "toss_pk_123"))
                    .thenReturn(pendingPayment);
            when(paymentProcessService.confirmTossPayment(any(TossConfirmRequest.class)))
                    .thenReturn(tossResponse);
            when(paymentMapper.toResponse(pendingPayment)).thenReturn(expectedResponse);

            // When
            PaymentResponse result = paymentService.confirmPayment(confirmRequest);

            // Then
            assertThat(result).isNotNull();
            assertThat(result.getPaymentId()).isEqualTo(1L);
            assertThat(result.getTotalAmount()).isEqualTo(100000L);

            verify(paymentProcessService).createPendingPayment(1L, "O1abcdef12", 100000L, "toss_pk_123");
            verify(paymentProcessService).confirmTossPayment(any(TossConfirmRequest.class));
            verify(paymentProcessService).publishPaymentResult(
                    eq(pendingPayment), eq(PaymentResultEvent.EventType.PAYMENT_COMPLETED), eq(tossResponse));
            verify(paymentEventPublisher).publishPaymentCompleted(any(PaymentCompletedEvent.class));
        }

        @Test
        @DisplayName("토스 결제 승인이 실패하면 PAYMENT_FAILED 이벤트를 발행하고 예외를 던진다")
        void confirmPayment_should_publishFailedEvent_when_tossRejected() {
            // Given
            when(paymentRepository.findByOrderId(1L)).thenReturn(Optional.empty());
            when(orderServiceClient.getOrderInfo(1L)).thenReturn(orderApiResponse);
            when(paymentProcessService.createPendingPayment(1L, "O1abcdef12", 100000L, "toss_pk_123"))
                    .thenReturn(pendingPayment);
            when(paymentProcessService.confirmTossPayment(any(TossConfirmRequest.class)))
                    .thenThrow(new DomainException(com.concert.msa.project.global.exception.DomainExceptionCode.PAYMENT_CONFIRM_FAILED));

            // When & Then
            DomainException exception = assertThrows(DomainException.class, () -> {
                paymentService.confirmPayment(confirmRequest);
            });

            assertThat(exception.getCode()).isEqualTo("PAYMENT_CONFIRM_FAILED");

            verify(paymentProcessService).publishPaymentResult(
                    eq(pendingPayment), eq(PaymentResultEvent.EventType.PAYMENT_FAILED), eq(null));
            verify(paymentEventPublisher, never()).publishPaymentCompleted(any(PaymentCompletedEvent.class));
        }

        @Test
        @DisplayName("결제 금액이 주문 금액과 불일치하면 PAYMENT_AMOUNT_MISMATCH 예외가 발생한다")
        void confirmPayment_should_throwException_when_amountMismatch() {
            // Given
            ReflectionTestUtils.setField(confirmRequest, "amount", 50000L);

            when(paymentRepository.findByOrderId(1L)).thenReturn(Optional.empty());
            when(orderServiceClient.getOrderInfo(1L)).thenReturn(orderApiResponse);

            // When & Then
            DomainException exception = assertThrows(DomainException.class, () -> {
                paymentService.confirmPayment(confirmRequest);
            });

            assertThat(exception.getCode()).isEqualTo("PAYMENT_AMOUNT_MISMATCH");

            verify(paymentProcessService, never()).createPendingPayment(any(), any(), any(), any());
        }
    }
}
