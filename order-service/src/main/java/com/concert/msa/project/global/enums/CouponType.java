package com.concert.msa.project.global.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum CouponType {
    FIXED_AMOUNT("정액할인"),
    PERCENTAGE("정률할인");

    private final String description;
}
