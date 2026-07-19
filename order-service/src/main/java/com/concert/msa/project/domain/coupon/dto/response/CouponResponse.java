package com.concert.msa.project.domain.coupon.dto.response;

import com.concert.msa.project.global.enums.CouponType;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.experimental.FieldDefaults;

@Getter
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class CouponResponse {

    Long couponId;
    String couponName;
    CouponType couponType;
    Long discountValue;
    Long minOrderAmount;
    Long maxDiscountAmount;
    LocalDateTime startDate;
    LocalDateTime endDate;
    Integer usageLimit;
    Integer issuedCount;
    Boolean isActive;
}
