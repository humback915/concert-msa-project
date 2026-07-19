package com.concert.msa.project.domain.coupon.dto.response;

import com.concert.msa.project.global.enums.CouponUserStatus;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.experimental.FieldDefaults;

@Getter
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class CouponUserResponse {

    Long couponUserId;
    String couponName;
    String code;
    CouponUserStatus status;
}
