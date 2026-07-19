package com.concert.msa.project.domain.payment.service;

import com.concert.msa.project.domain.payment.dto.response.PaymentRefundResponse;
import com.concert.msa.project.domain.payment.entity.Payment;
import com.concert.msa.project.domain.payment.entity.PaymentRefund;
import com.concert.msa.project.domain.payment.mapper.PaymentMapper;
import com.concert.msa.project.global.enums.PaymentStatus;
import com.concert.msa.project.global.enums.RefundStatus;
import com.concert.msa.project.global.event.PaymentEventPublisher;
import com.concert.msa.project.global.event.RefundCompletedEvent;
import com.concert.msa.project.global.exception.DomainException;
import com.concert.msa.project.global.exception.DomainExceptionCode;
import com.concert.msa.project.global.external.client.OrderServiceClient;
import com.concert.msa.project.global.external.dto.OrderInfoResponse;
import com.concert.msa.project.global.external.toss.TossCancelRequest;
import com.concert.msa.project.global.external.toss.TossPaymentsClient;
import com.concert.msa.project.global.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentAdminService {

    // Service
    private final PaymentProcessService paymentProcessService;

    // Mapper
    private final PaymentMapper paymentMapper;

    // External
    private final TossPaymentsClient tossPaymentsClient;
    private final OrderServiceClient orderServiceClient;

    // Kafka Pub
    private final PaymentEventPublisher paymentEventPublisher;

    public PaymentRefundResponse approveRefund(Long paymentId, Long refundId) {
        // 1. Payment, PaymentRefund 조회 + 상태 검증
        Payment payment = paymentProcessService.findPayment(paymentId);
        validateRefundableStatus(payment);

        PaymentRefund refund = paymentProcessService.findRefund(refundId);

        if (refund.getStatus() != RefundStatus.REQUESTED) {
            throw new DomainException(DomainExceptionCode.REFUND_NOT_REQUESTED);
        }

        // 2. 토스 환불 처리
        cancelTossPayment(payment.getPaymentKey(), refund.getReason(), refund.getRefundAmount());

        // 3. 환불 승인 처리 (DB write)
        paymentProcessService.processRefundApproval(payment, refund);

        // 4. OrderItem 상태 변경 (REFUNDED) - OpenFeign -> order-service
        orderServiceClient.updateOrderItemRefunded(payment.getOrderId(), refund.getOrderItemId());

        // 5. Kafka "payment-refunded" 이벤트 발행
        ApiResponse<OrderInfoResponse> orderResponse = orderServiceClient.getOrderInfo(payment.getOrderId());
        OrderInfoResponse orderInfo = orderResponse.getData();

        RefundCompletedEvent event = RefundCompletedEvent.builder()
                .orderId(payment.getOrderId())
                .seatIds(orderInfo != null ? orderInfo.getSeatIds() : null)
                .build();
        paymentEventPublisher.publishRefundCompleted(event);

        log.info("[PaymentAdminService] 환불 승인 완료: refundId={}, paymentId={}", refundId, paymentId);

        // 6. 응답 반환
        return paymentMapper.toRefundResponse(refund);
    }

    private void cancelTossPayment(String paymentKey, String reason, Long amount) {
        TossCancelRequest cancelRequest = TossCancelRequest.builder()
                .cancelReason(reason != null ? reason : "환불 요청")
                .cancelAmount(amount)
                .build();

        try {
            tossPaymentsClient.cancelPayment(paymentKey, cancelRequest);
        } catch (Exception e) {
            log.error("[PaymentAdminService] 토스 환불 처리 실패: {}", e.getMessage());
            throw new DomainException(DomainExceptionCode.REFUND_FAILED);
        }
    }

    private void validateRefundableStatus(Payment payment) {
        if (payment.getStatus() != PaymentStatus.COMPLETED
                && payment.getStatus() != PaymentStatus.PARTIALLY_REFUNDED) {
            throw new DomainException(DomainExceptionCode.REFUND_NOT_REQUESTED);
        }
    }
}
