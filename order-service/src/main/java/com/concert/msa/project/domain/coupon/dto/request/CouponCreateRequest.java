package com.concert.msa.project.domain.coupon.dto.request;

import com.concert.msa.project.global.enums.CouponType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldDefaults;

@Getter
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class CouponCreateRequest {

    @NotBlank(message = "쿠폰명은 필수입니다.")
    String couponName;

    @NotNull(message = "쿠폰 타입은 필수입니다.")
    CouponType couponType;

    @NotNull(message = "할인 값은 필수입니다.")
    Long discountValue;

    @NotNull(message = "최소 주문 금액은 필수입니다.")
    Long minOrderAmount;

    @NotNull(message = "최대 할인 한도는 필수입니다.")
    Long maxDiscountAmount;

    @NotNull(message = "시작일은 필수입니다.")
    LocalDateTime startDate;

    @NotNull(message = "종료일은 필수입니다.")
    LocalDateTime endDate;

    @NotNull(message = "발급 수량은 필수입니다.")
    Integer usageLimit;
}
