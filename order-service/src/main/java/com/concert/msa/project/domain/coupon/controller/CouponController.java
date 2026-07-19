package com.concert.msa.project.domain.coupon.controller;

import com.concert.msa.project.domain.coupon.dto.request.CouponCreateRequest;
import com.concert.msa.project.domain.coupon.dto.request.CouponIssueRequest;
import com.concert.msa.project.domain.coupon.dto.response.CouponResponse;
import com.concert.msa.project.domain.coupon.dto.response.CouponUserResponse;
import com.concert.msa.project.domain.coupon.service.CouponService;
import com.concert.msa.project.global.exception.DomainException;
import com.concert.msa.project.global.exception.DomainExceptionCode;
import com.concert.msa.project.global.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/coupons")
public class CouponController {

    private final CouponService couponService;

    @Operation(summary = "쿠폰 생성", description = "관리자가 새로운 쿠폰을 생성합니다.")
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CouponResponse> createCoupon(
            @Valid @RequestBody CouponCreateRequest request) {
        return ApiResponse.ok(couponService.createCoupon(request));
    }

    @Operation(summary = "쿠폰 목록 조회", description = "쿠폰 목록을 페이징으로 조회합니다.")
    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<Page<CouponResponse>> getCoupons(
            @PageableDefault(size = 10) Pageable pageable) {
        return ApiResponse.ok(couponService.getCoupons(pageable));
    }

    @Operation(summary = "쿠폰 상세 조회", description = "쿠폰 상세 정보를 조회합니다.")
    @GetMapping("/{couponId}")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<CouponResponse> getCoupon(@PathVariable Long couponId) {
        return ApiResponse.ok(couponService.getCoupon(couponId));
    }

    @Operation(summary = "쿠폰 발급", description = "사용자가 쿠폰을 발급받습니다.")
    @PostMapping("/issue")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CouponUserResponse> issueCoupon(
            @Valid @RequestBody CouponIssueRequest request,
            HttpServletRequest httpRequest) {
        Long userId = getUserId(httpRequest);
        return ApiResponse.ok(couponService.issueCoupon(userId, request));
    }

    private Long getUserId(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("userId") == null) {
            throw new DomainException(DomainExceptionCode.UNAUTHORIZED);
        }
        return (Long) session.getAttribute("userId");
    }
}
