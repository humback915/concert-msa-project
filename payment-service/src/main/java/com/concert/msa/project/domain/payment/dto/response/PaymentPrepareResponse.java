package com.concert.msa.project.domain.payment.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@AllArgsConstructor
public class PaymentPrepareResponse {

    private Long orderId;
    private String orderNumber; // toss에 전달할 orderId와 매칭
    private Long amount;
}
