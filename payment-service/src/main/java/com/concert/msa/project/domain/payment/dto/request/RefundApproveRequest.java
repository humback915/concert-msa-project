package com.concert.msa.project.domain.payment.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldDefaults;

@Getter
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class RefundApproveRequest {

    @NotNull(message = "결제 ID는 필수입니다.")
    Long paymentId;

    @NotNull(message = "환불 ID는 필수입니다.")
    Long refundId;
}