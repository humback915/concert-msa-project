package com.concert.msa.project.global.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum RefundType {
    FULL("전액환불"),
    PARTIAL("부분환불");

    private final String description;
}
