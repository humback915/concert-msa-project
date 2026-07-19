package com.concert.msa.project.domain.payment.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldDefaults;

@Getter
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class PaymentConfirmRequest {

    @NotBlank(message = "paymentKey는 필수입니다. 통합결제창에서 결제 인증 후 할당받는 키")
    String paymentKey;

    @NotBlank(message = "채번 주문번호는 필수입니다. 통합결제창 전 준비단계에서 생성하는 주문번호")
    String orderNumber;

    @NotNull(message = "주문 ID는 필수입니다.")
    Long orderId;

    @NotNull(message = "결제 금액은 필수입니다.")
    Long amount;
}
