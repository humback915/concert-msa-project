package com.concert.msa.project.global.external.toss;

import com.concert.msa.project.domain.payment.entity.Payment;
import com.concert.msa.project.domain.payment.repository.PaymentRepository;
import com.concert.msa.project.global.enums.PaymentStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/webhook/toss")
public class TossWebhookController {

    private final PaymentRepository paymentRepository;

    @PostMapping
    @Transactional
    public ResponseEntity<Void> handleWebhook(@RequestBody TossWebhookRequest request) {
        log.info("[TossWebhook] 이벤트 수신: eventType={}, orderId={}, status={}",
                request.getEventType(),
                request.getData().getOrderId(),
                request.getData().getStatus());

        if (!"PAYMENT_STATUS_CHANGED".equals(request.getEventType())) {
            return ResponseEntity.ok().build();
        }

        String status = request.getData().getStatus();
        String orderId = request.getData().getOrderId();

        switch (status) {
            case "EXPIRED", "ABORTED" -> handlePaymentFailed(orderId, status);
            case "CANCELED" -> handlePaymentCanceled(orderId);
            default -> log.info("[TossWebhook] 처리 불필요한 상태: status={}", status);
        }

        return ResponseEntity.ok().build();
    }

    private void handlePaymentFailed(String orderId, String status) {
        paymentRepository.findByOrderNumber(orderId).ifPresent(payment -> {
            if (payment.getStatus() == PaymentStatus.PENDING) {
                payment.setStatus(PaymentStatus.FAILED);
                log.info("[TossWebhook] 결제 실패 처리: orderNumber={}, status={}", orderId, status);
            }
        });
    }

    private void handlePaymentCanceled(String orderId) {
        paymentRepository.findByOrderNumber(orderId).ifPresent(payment -> {
            log.info("[TossWebhook] 결제 취소 알림: orderNumber={}, currentStatus={}", orderId, payment.getStatus());
        });
    }
}