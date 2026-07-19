package com.concert.msa.project.domain.coupon.repository;

import com.concert.msa.project.domain.coupon.entity.CouponUser;
import com.concert.msa.project.global.enums.CouponUserStatus;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CouponUserRepository extends JpaRepository<CouponUser, Long> {

    Optional<CouponUser> findByCodeAndStatus(String code, CouponUserStatus status);

    boolean existsByCouponIdAndUserId(Long couponId, Long userId);
}
