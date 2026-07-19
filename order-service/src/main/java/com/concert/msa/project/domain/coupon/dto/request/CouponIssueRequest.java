package com.concert.msa.project.domain.coupon.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldDefaults;

@Getter
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class CouponIssueRequest {

    @NotNull(message = "쿠폰 ID는 필수입니다.")
    Long couponId;
}
