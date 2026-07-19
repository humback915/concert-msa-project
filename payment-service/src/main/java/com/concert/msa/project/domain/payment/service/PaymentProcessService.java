package com.concert.msa.project.domain.payment.service;

import com.concert.msa.project.domain.payment.dto.request.PaymentRefundRequest;
import com.concert.msa.project.domain.payment.entity.Payment;
import com.concert.msa.project.domain.payment.entity.PaymentRefund;
import com.concert.msa.project.domain.payment.repository.PaymentRefundRepository;
import com.concert.msa.project.domain.payment.repository.PaymentRepository;
import com.concert.msa.project.global.enums.PaymentStatus;
import com.concert.msa.project.global.enums.RefundStatus;
import com.concert.msa.project.global.event.PaymentEventPublisher;
import com.concert.msa.project.global.event.PaymentResultEvent;
import com.concert.msa.project.global.exception.DomainException;
import com.concert.msa.project.global.exception.DomainExceptionCode;
import com.concert.msa.project.global.external.toss.TossConfirmRequest;
import com.concert.msa.project.global.external.toss.TossConfirmResponse;
import com.concert.msa.project.global.external.toss.TossPaymentsClient;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentProcessService {

    // Repository
    private final PaymentRepository paymentRepository;
    private final PaymentRefundRepository paymentRefundRepository;

    // External
    private final TossPaymentsClient tossPaymentsClient;

    // Kafka Pub
    private final PaymentEventPublisher paymentEventPublisher;

    @Transactional
    public Payment createPendingPayment(Long orderId, String orderNumber, Long totalAmount, String paymentKey) {
        Payment payment = Payment.builder()
                .orderId(orderId)
                .orderNumber(orderNumber)
                .totalAmount(totalAmount)
                .refundedAmount(0L)
                .paymentKey(paymentKey)
                .status(PaymentStatus.PENDING)
                .build();

        paymentRepository.save(payment);

        log.info("[PaymentProcessService] PENDING 결제 생성: paymentId={}, orderId={}", payment.getId(), orderId);

        return payment;
    }

    public TossConfirmResponse confirmTossPayment(TossConfirmRequest tossRequest) {
        try {
            return tossPaymentsClient.confirmPayment(tossRequest);
        } catch (Exception e) {
            log.error("[PaymentProcessService] 토스 결제 승인 실패: {}", e.getMessage());
            throw new DomainException(DomainExceptionCode.PAYMENT_CONFIRM_FAILED);
        }
    }

    public void publishPaymentResult(Payment payment, PaymentResultEvent.EventType eventType, TossConfirmResponse tossResponse) {
        PaymentResultEvent.PaymentResultEventBuilder event = PaymentResultEvent.builder()
                .eventType(eventType)
                .paymentId(payment.getId())
                .orderId(payment.getOrderId());

        if (tossResponse != null) {
            event.paymentKey(tossResponse.getPaymentKey())
                    .method(tossResponse.getMethod());
        }

        paymentEventPublisher.publishPaymentResult(event.build());

        log.info("[PaymentProcessService] 결제 결과 이벤트 발행: type={}, paymentId={}, orderId={}",
                eventType, payment.getId(), payment.getOrderId());
    }

    @Transactional
    public PaymentRefund createRefundRequest(Payment payment, PaymentRefundRequest request) {
        PaymentRefund refund = PaymentRefund.builder()
                .payment(payment)
                .orderItemId(request.getOrderItemId())
                .type(request.getType())
                .refundAmount(request.getRefundAmount())
                .reason(request.getReason())
                .status(RefundStatus.REQUESTED)
                .requestedDate(LocalDateTime.now())
                .build();

        paymentRefundRepository.save(refund);

        log.info("[PaymentProcessService] 환불 요청 생성 완료: refundId={}, paymentId={}", refund.getId(), payment.getId());

        return refund;
    }

    @Transactional
    public void processRefundApproval(Payment payment, PaymentRefund refund) {
        // PaymentRefund 상태: REQUESTED -> COMPLETED
        refund.setStatus(RefundStatus.COMPLETED);
        refund.setProcessedDate(LocalDateTime.now());

        // Payment.refundedAmount 누적
        payment.setRefundedAmount(payment.getRefundedAmount() + refund.getRefundAmount());

        // Payment 상태: PARTIALLY_REFUNDED 또는 REFUNDED
        if (payment.getRefundedAmount().equals(payment.getTotalAmount())) {
            payment.setStatus(PaymentStatus.REFUNDED);
        }
        else {
            payment.setStatus(PaymentStatus.PARTIALLY_REFUNDED);
        }

        log.info("[PaymentProcessService] 환불 승인 처리 완료: refundId={}, paymentId={}", refund.getId(), payment.getId());
    }

    @Transactional(readOnly = true)
    public Payment findPayment(Long paymentId) {
        return paymentRepository.findById(paymentId)
                .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_PAYMENT));
    }

    @Transactional(readOnly = true)
    public PaymentRefund findRefund(Long refundId) {
        return paymentRefundRepository.findById(refundId)
                .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_REFUND));
    }
}
