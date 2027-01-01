package com.sparta.store_api.domain.coupon.repository;

import com.sparta.store_api.domain.coupon.entity.UserCoupon;
import io.lettuce.core.dynamic.annotation.Param;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface UserCouponRepository extends JpaRepository<UserCoupon, Long> {

    boolean existsByUserIdAndCouponId(Long userId, Long couponId);

    // 정책 정보를 함께 조회, 최신 발급 순
    @Query("select uc from UserCoupon uc join fetch uc.coupon where uc.userId = :userId order by uc.id desc")
    List<UserCoupon> findAllWithCoupon(@Param("userId") Long userId);

    // 사용 전에 잠근다. 다른 회원의 쿠폰은 조회되지 않는다.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select uc from UserCoupon uc where uc.id = :id and uc.userId = :userId")
    Optional<UserCoupon> findByIdAndUserIdForUpdate(@Param("id") Long id, @Param("userId") Long userId);

}
