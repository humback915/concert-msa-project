package com.concert.msa.project.domain.payment.service;

import com.concert.msa.project.domain.payment.dto.request.PaymentConfirmRequest;
import com.concert.msa.project.domain.payment.dto.response.PaymentPrepareResponse;
import com.concert.msa.project.domain.payment.dto.response.PaymentResponse;
import com.concert.msa.project.domain.payment.entity.Payment;
import com.concert.msa.project.domain.payment.mapper.PaymentMapper;
import com.concert.msa.project.domain.payment.repository.PaymentRepository;
import com.concert.msa.project.global.event.PaymentCompletedEvent;
import com.concert.msa.project.global.event.PaymentEventPublisher;
import com.concert.msa.project.global.event.PaymentResultEvent;
import com.concert.msa.project.global.exception.DomainException;
import com.concert.msa.project.global.exception.DomainExceptionCode;
import com.concert.msa.project.global.external.client.OrderServiceClient;
import com.concert.msa.project.global.external.dto.OrderInfoResponse;
import com.concert.msa.project.global.external.toss.TossConfirmRequest;
import com.concert.msa.project.global.external.toss.TossConfirmResponse;
import com.concert.msa.project.global.response.ApiResponse;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    // Mapper
    private final PaymentMapper paymentMapper;

    // Repository
    private final PaymentRepository paymentRepository;

    // External
    private final OrderServiceClient orderServiceClient;

    // Kafka Pub
    private final PaymentEventPublisher paymentEventPublisher;

    // Process
    private final PaymentProcessService paymentProcessService;

    public PaymentPrepareResponse preparePayment(Long orderId) {
        // 주문 존재 여부 검증(order-service)
        OrderInfoResponse orderInfo = searchOrderInfoFromOrderService(orderId);

        // 이미 결제된 주문인지 검증
        paymentRepository.findByOrderId(orderId).ifPresent(payment -> {
            throw new DomainException(DomainExceptionCode.DUPLICATE_PAYMENT);
        });

        // 주문번호 채번: O{orderId}{UUID 8자리}
        String orderNumber = "O" + orderId + UUID.randomUUID().toString().replace("-", "").substring(0, 8);

        log.info("[PaymentService] 결제 준비 완료: orderId={}, orderNumber={}, amount={}", orderId, orderNumber, orderInfo.getTotalAmount());

        return PaymentPrepareResponse.builder()
                .orderId(orderId)
                .orderNumber(orderNumber)
                .amount(orderInfo.getTotalAmount())
                .build();
    }

    public PaymentResponse confirmPayment(PaymentConfirmRequest request) {
        // 1. 중복 결제 검증 (DB 기반)
        paymentRepository.findByOrderId(request.getOrderId()).ifPresent(payment -> {
            throw new DomainException(DomainExceptionCode.DUPLICATE_PAYMENT);
        });

        // 2. 주문 조회 + 금액 검증
        OrderInfoResponse orderInfo = validateOrderAndTotalAmount(request.getOrderId(), request.getAmount());

        // 3. Payment PENDING 상태로 DB 저장 (paymentKey는 토스에서 받은 값)
        Payment payment = paymentProcessService.createPendingPayment(
                request.getOrderId(), request.getOrderNumber(), request.getAmount(), request.getPaymentKey());

        // 4. 토스 결제 승인
        TossConfirmRequest tossRequest = TossConfirmRequest.builder()
                .paymentKey(request.getPaymentKey())
                .orderId(request.getOrderNumber())
                .amount(request.getAmount())
                .build();

        TossConfirmResponse tossResponse;
        try {
            tossResponse = paymentProcessService.confirmTossPayment(tossRequest);
        } catch (Exception e) {
            // 토스 승인 실패 -> PAYMENT_FAILED 이벤트 발행 (Consumer가 PENDING -> FAILED 변경)
            paymentProcessService.publishPaymentResult(payment, PaymentResultEvent.EventType.PAYMENT_FAILED, null);
            throw e;
        }

        // 5. 토스 승인 성공 -> PAYMENT_COMPLETED 이벤트 발행 (Consumer가 PENDING -> COMPLETED 변경)
        paymentProcessService.publishPaymentResult(payment, PaymentResultEvent.EventType.PAYMENT_COMPLETED, tossResponse);

        // 6. Kafka "payment-completed" 이벤트 발행 (concert/order 서비스용)
        PaymentCompletedEvent event = PaymentCompletedEvent.builder()
                .orderId(request.getOrderId())
                .paymentKey(request.getPaymentKey())
                .totalAmount(request.getAmount())
                .seatIds(orderInfo.getSeatIds())
                .build();
        paymentEventPublisher.publishPaymentCompleted(event);

        log.info("[PaymentService] 결제 완료: paymentId={}, orderId={}", payment.getId(), request.getOrderId());

        // 7. 응답 반환
        return paymentMapper.toResponse(payment);
    }

    private OrderInfoResponse searchOrderInfoFromOrderService(Long orderId) {
        ApiResponse<OrderInfoResponse> orderResponse = orderServiceClient.getOrderInfo(orderId);
        OrderInfoResponse orderInfo = orderResponse.getData();

        if (orderInfo == null) {
            throw new DomainException(DomainExceptionCode.ORDER_NOT_FOUND);
        }
        return orderInfo;
    }

    private OrderInfoResponse validateOrderAndTotalAmount(Long orderId, Long amount) {
        OrderInfoResponse orderInfo = searchOrderInfoFromOrderService(orderId);
        if (!orderInfo.getTotalAmount().equals(amount)) {
            throw new DomainException(DomainExceptionCode.PAYMENT_AMOUNT_MISMATCH);
        }
        return orderInfo;
    }
}
