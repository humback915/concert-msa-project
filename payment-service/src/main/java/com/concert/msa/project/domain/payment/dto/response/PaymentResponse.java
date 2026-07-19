package com.concert.msa.project.domain.payment.dto.response;

import com.concert.msa.project.global.enums.PaymentStatus;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.experimental.FieldDefaults;

@Getter
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class PaymentResponse {

    Long paymentId;
    Long orderId;
    String paymentKey;
    Long totalAmount;
    Long refundedAmount;
    String method;
    PaymentStatus status;
}
