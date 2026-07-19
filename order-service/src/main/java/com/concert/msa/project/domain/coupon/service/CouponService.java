package com.concert.msa.project.domain.coupon.service;

import com.concert.msa.project.domain.coupon.dto.request.CouponCreateRequest;
import com.concert.msa.project.domain.coupon.dto.request.CouponIssueRequest;
import com.concert.msa.project.domain.coupon.dto.response.CouponResponse;
import com.concert.msa.project.domain.coupon.dto.response.CouponUserResponse;
import com.concert.msa.project.domain.coupon.entity.Coupon;
import com.concert.msa.project.domain.coupon.entity.CouponUser;
import com.concert.msa.project.domain.coupon.mapper.CouponMapper;
import com.concert.msa.project.domain.coupon.repository.CouponRepository;
import com.concert.msa.project.domain.coupon.repository.CouponUserRepository;
import com.concert.msa.project.global.enums.CouponUserStatus;
import com.concert.msa.project.global.exception.DomainException;
import com.concert.msa.project.global.exception.DomainExceptionCode;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CouponService {

    private final CouponRepository couponRepository;
    private final CouponUserRepository couponUserRepository;
    private final CouponMapper couponMapper;

    @Transactional
    public CouponResponse createCoupon(CouponCreateRequest request) {
        if (request.getEndDate().isBefore(request.getStartDate())) {
            throw new DomainException(DomainExceptionCode.COUPON_INVALID_DATE);
        }
        Coupon coupon = couponMapper.toEntity(request);
        couponRepository.save(coupon);
        return couponMapper.toResponse(coupon);
    }

    @Transactional(readOnly = true)
    public Page<CouponResponse> getCoupons(Pageable pageable) {
        return couponRepository.findAll(pageable)
                .map(couponMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public CouponResponse getCoupon(Long couponId) {
        Coupon coupon = findCoupon(couponId);
        return couponMapper.toResponse(coupon);
    }

    @Transactional
    public CouponUserResponse issueCoupon(Long userId, CouponIssueRequest request) {
        Coupon coupon = findCoupon(request.getCouponId());
        coupon.validateForIssuance();

        if (couponUserRepository.existsByCouponIdAndUserId(coupon.getId(), userId)) {
            throw new DomainException(DomainExceptionCode.COUPON_ALREADY_ISSUED);
        }

        coupon.incrementIssuedCount();

        CouponUser couponUser = CouponUser.builder()
                .couponId(coupon.getId())
                .userId(userId)
                .code(UUID.randomUUID().toString())
                .build();

        couponUserRepository.save(couponUser);

        return couponMapper.toUserResponse(couponUser, coupon);
    }

    @Transactional
    public CouponApplyResult applyCoupon(String couponCode, Long orderAmount) {
        CouponUser couponUser = couponUserRepository
                .findByCodeAndStatus(couponCode, CouponUserStatus.ISSUED)
                .orElseThrow(() -> new DomainException(DomainExceptionCode.COUPON_USER_NOT_FOUND));

        Coupon coupon = findCoupon(couponUser.getCouponId());
        coupon.validate(orderAmount);

        Long discountAmount = coupon.calculateDiscount(orderAmount);
        couponUser.use();

        return new CouponApplyResult(couponUser.getId(), discountAmount);
    }

    private Coupon findCoupon(Long couponId) {
        return couponRepository.findById(couponId)
                .orElseThrow(() -> new DomainException(DomainExceptionCode.COUPON_NOT_FOUND));
    }
}
