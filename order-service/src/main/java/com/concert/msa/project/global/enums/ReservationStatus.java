package com.concert.msa.project.global.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ReservationStatus {
    HOLDING("예약중"),
    ORDERED("주문완료"),
    EXPIRED("만료"),
    CANCELLED("취소");

    private final String description;
}
