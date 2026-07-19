package com.concert.msa.project.global.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum PaymentStatus {
    PENDING("결제대기"),
    COMPLETED("결제완료"),
    FAILED("결제실패"),
    PARTIALLY_REFUNDED("부분환불"),
    REFUNDED("전액환불");

    private final String description;
}
