package com.concert.msa.project.domain.coupon.entity;

import com.concert.msa.project.global.entity.BaseEntity;
import com.concert.msa.project.global.enums.CouponType;
import com.concert.msa.project.global.exception.DomainException;
import com.concert.msa.project.global.exception.DomainExceptionCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.DynamicInsert;
import org.hibernate.annotations.DynamicUpdate;

@Entity
@Table(name = "coupons")
@Getter
@DynamicInsert
@DynamicUpdate
@FieldDefaults(level = AccessLevel.PRIVATE)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Coupon extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Column(nullable = false, length = 100)
    String couponName;

    @Column(nullable = false, length = 30)
    @Enumerated(EnumType.STRING)
    CouponType couponType;

    @Column(nullable = false)
    Long discountValue;

    @Column(nullable = false)
    Long minOrderAmount;

    @Column(nullable = false)
    Long maxDiscountAmount;

    @Column(nullable = false)
    LocalDateTime startDate;

    @Column(nullable = false)
    LocalDateTime endDate;

    @Column(nullable = false)
    Integer usageLimit;

    @Column(nullable = false)
    Integer issuedCount;

    @Column(nullable = false)
    Boolean isActive;

    @Builder
    public Coupon(String couponName, CouponType couponType, Long discountValue,
            Long minOrderAmount, Long maxDiscountAmount, LocalDateTime startDate,
            LocalDateTime endDate, Integer usageLimit) {
        this.couponName = couponName;
        this.couponType = couponType;
        this.discountValue = discountValue;
        this.minOrderAmount = minOrderAmount;
        this.maxDiscountAmount = maxDiscountAmount;
        this.startDate = startDate;
        this.endDate = endDate;
        this.usageLimit = usageLimit;
        this.issuedCount = 0;
        this.isActive = true;
    }

    public void validate(Long orderAmount) {
        if (!isActive) {
            throw new DomainException(DomainExceptionCode.COUPON_NOT_ACTIVE);
        }
        LocalDateTime now = LocalDateTime.now();
        if (now.isBefore(startDate) || now.isAfter(endDate)) {
            throw new DomainException(DomainExceptionCode.COUPON_EXPIRED);
        }
        if (issuedCount >= usageLimit) {
            throw new DomainException(DomainExceptionCode.COUPON_USAGE_LIMIT_EXCEEDED);
        }
        if (orderAmount < minOrderAmount) {
            throw new DomainException(DomainExceptionCode.COUPON_MIN_ORDER_NOT_MET);
        }
    }

    public void validateForIssuance() {
        if (!isActive) {
            throw new DomainException(DomainExceptionCode.COUPON_NOT_ACTIVE);
        }
        LocalDateTime now = LocalDateTime.now();
        if (now.isBefore(startDate) || now.isAfter(endDate)) {
            throw new DomainException(DomainExceptionCode.COUPON_EXPIRED);
        }
        if (issuedCount >= usageLimit) {
            throw new DomainException(DomainExceptionCode.COUPON_USAGE_LIMIT_EXCEEDED);
        }
    }

    public Long calculateDiscount(Long orderAmount) {
        return switch (couponType) {
            case PERCENTAGE -> {
                long discount = orderAmount * discountValue / 100;
                yield Math.min(discount, maxDiscountAmount);
            }
            case FIXED_AMOUNT -> Math.min(discountValue, orderAmount);
        };
    }

    public void incrementIssuedCount() {
        this.issuedCount++;
    }
}
