package com.concert.msa.project.domain.payment.dto.request;

import com.concert.msa.project.global.enums.RefundType;
import jakarta.validation.constraints.NotNull;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldDefaults;

@Getter
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class PaymentRefundRequest {

    @NotNull(message = "결제 ID는 필수입니다.")
    Long paymentId;

    Long orderItemId;

    @NotNull(message = "환불 유형은 필수입니다. 전체=FULL, 부분=PARTIAL")
    RefundType type;

    @NotNull(message = "환불 금액은 필수입니다.")
    Long refundAmount;

    String reason;
}
