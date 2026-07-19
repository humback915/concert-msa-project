package com.concert.msa.project.global.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum CouponUserStatus {
    ISSUED("발급됨"),
    USED("사용됨");

    private final String description;
}
