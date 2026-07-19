package com.concert.msa.project.domain.coupon.mapper;

import com.concert.msa.project.domain.coupon.dto.request.CouponCreateRequest;
import com.concert.msa.project.domain.coupon.dto.response.CouponResponse;
import com.concert.msa.project.domain.coupon.dto.response.CouponUserResponse;
import com.concert.msa.project.domain.coupon.entity.Coupon;
import com.concert.msa.project.domain.coupon.entity.CouponUser;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface CouponMapper {

    Coupon toEntity(CouponCreateRequest request);

    @Mapping(source = "id", target = "couponId")
    CouponResponse toResponse(Coupon coupon);

    @Mapping(source = "couponUser.id", target = "couponUserId")
    @Mapping(source = "coupon.couponName", target = "couponName")
    @Mapping(source = "couponUser.code", target = "code")
    @Mapping(source = "couponUser.status", target = "status")
    CouponUserResponse toUserResponse(CouponUser couponUser, Coupon coupon);
}
