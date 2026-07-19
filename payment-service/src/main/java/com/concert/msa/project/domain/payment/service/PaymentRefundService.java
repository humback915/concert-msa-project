package com.concert.msa.project.domain.payment.service;

import com.concert.msa.project.domain.payment.dto.request.PaymentRefundRequest;
import com.concert.msa.project.domain.payment.dto.response.PaymentRefundResponse;
import com.concert.msa.project.domain.payment.entity.Payment;
import com.concert.msa.project.domain.payment.entity.PaymentRefund;
import com.concert.msa.project.domain.payment.mapper.PaymentMapper;
import com.concert.msa.project.global.enums.PaymentStatus;
import com.concert.msa.project.global.exception.DomainException;
import com.concert.msa.project.global.exception.DomainExceptionCode;
import com.concert.msa.project.global.external.client.OrderServiceClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentRefundService {

    // Mapper
    private final PaymentMapper paymentMapper;

    // Service
    private final PaymentProcessService paymentProcessService;

    // External
    private final OrderServiceClient orderServiceClient;

    public PaymentRefundResponse requestRefund(Long paymentId, PaymentRefundRequest request) {
        // 1. Payment 조회 + 상태 검증 (COMPLETED or PARTIALLY_REFUNDED)
        Payment payment = paymentProcessService.findPayment(paymentId);
        validatePaymentRefundableStatus(payment);

        // 2. 환불 금액 검증
        long remainingAmount = payment.getTotalAmount() - payment.getRefundedAmount();
        if (request.getRefundAmount() > remainingAmount) {
            throw new DomainException(DomainExceptionCode.REFUND_AMOUNT_EXCEEDED);
        }

        // 3. PaymentRefund 생성 (REQUESTED) + 저장
        PaymentRefund refund = paymentProcessService.createRefundRequest(payment, request);

        // 4. OrderItem 상태 변경 (REFUND_REQUESTED) - OpenFeign -> order-service
        orderServiceClient.updateOrderItemRefundRequested(payment.getOrderId(), request.getOrderItemId());

        log.info("[PaymentRefundService] 환불 요청 생성: refundId={}, paymentId={}", refund.getId(), paymentId);

        // 5. 응답 반환
        return paymentMapper.toRefundResponse(refund);
    }

    private void validatePaymentRefundableStatus(Payment payment) {
        if (payment.getStatus() != PaymentStatus.COMPLETED
                && payment.getStatus() != PaymentStatus.PARTIALLY_REFUNDED) {
            throw new DomainException(DomainExceptionCode.REFUND_NOT_REQUESTED);
        }
    }
}
