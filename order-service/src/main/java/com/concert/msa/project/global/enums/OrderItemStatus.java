package com.concert.msa.project.global.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum OrderItemStatus {
    ORDERED("주문완료"),
    CANCEL_REQUESTED("취소요청"),
    CANCELLED("취소완료"),
    REFUND_REQUESTED("환불요청"),
    REFUNDED("환불완료");

    private final String description;
}
