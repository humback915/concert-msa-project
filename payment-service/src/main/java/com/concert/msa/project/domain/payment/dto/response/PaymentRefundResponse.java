package com.concert.msa.project.domain.payment.dto.response;

import com.concert.msa.project.global.enums.RefundStatus;
import com.concert.msa.project.global.enums.RefundType;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.experimental.FieldDefaults;

@Getter
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class PaymentRefundResponse {

    Long refundId;
    Long paymentId;
    Long orderItemId;
    RefundType type;
    Long refundAmount;
    String reason;
    RefundStatus status;
    LocalDateTime requestedDate;
    LocalDateTime processedDate;
}
