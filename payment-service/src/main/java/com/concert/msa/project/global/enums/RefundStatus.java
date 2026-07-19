package com.concert.msa.project.global.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum RefundStatus {
    REQUESTED("환불요청"),
    APPROVED("환불승인"),
    COMPLETED("환불완료"),
    REJECTED("환불거부"),
    FAILED("환불실패");

    private final String description;
}
