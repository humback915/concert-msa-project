package com.concert.msa.project.domain.coupon.entity;

import com.concert.msa.project.global.entity.BaseEntity;
import com.concert.msa.project.global.enums.CouponUserStatus;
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
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.DynamicInsert;
import org.hibernate.annotations.DynamicUpdate;

@Entity
@Table(name = "coupon_users")
@Getter
@DynamicInsert
@DynamicUpdate
@FieldDefaults(level = AccessLevel.PRIVATE)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CouponUser extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Column(nullable = false)
    Long couponId;

    @Column(nullable = false)
    Long userId;

    @Column(nullable = false, unique = true, length = 36)
    String code;

    @Column(nullable = false, length = 30)
    @Enumerated(EnumType.STRING)
    CouponUserStatus status;

    @Builder
    public CouponUser(Long couponId, Long userId, String code) {
        this.couponId = couponId;
        this.userId = userId;
        this.code = code;
        this.status = CouponUserStatus.ISSUED;
    }

    public void use() {
        if (status != CouponUserStatus.ISSUED) {
            throw new DomainException(DomainExceptionCode.COUPON_ALREADY_USED);
        }
        this.status = CouponUserStatus.USED;
    }
}
