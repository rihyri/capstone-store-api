package com.sparta.store_api.domain.coupon.dto.response;

import com.sparta.store_api.domain.coupon.entity.Coupon;
import com.sparta.store_api.domain.coupon.entity.CouponTargetType;
import com.sparta.store_api.domain.coupon.entity.CouponType;
import com.sparta.store_api.domain.coupon.entity.UserCoupon;
import com.sparta.store_api.domain.coupon.entity.UserCouponStatus;
import java.time.LocalDateTime;

public record UserCouponResponse(
    Long userCouponId,
    Long couponId,
    String name,
    CouponType type,
    int discountValue,
    Integer maxDiscount,
    int minOrderAmount,
    CouponTargetType targetType,
    String targetValue,
    UserCouponStatus status,
    boolean usable,
    LocalDateTime startDate,
    LocalDateTime issuedAt,
    LocalDateTime expiresAt,
    LocalDateTime usedAt
) {

    public static UserCouponResponse of(UserCoupon userCoupon, LocalDateTime now) {
        Coupon coupon = userCoupon.getCoupon();
        UserCouponStatus status = userCoupon.statusAt(now);
        return new UserCouponResponse(
            userCoupon.getId(),
            coupon.getId(),
            coupon.getName(),
            coupon.getType(),
            coupon.getDiscountValue(),
            coupon.getMaxDiscount(),
            coupon.getMinOrderAmount(),
            coupon.getTargetType(),
            coupon.getTargetValue(),
            status,
            status == UserCouponStatus.AVAILABLE,
            coupon.getStartDate(),
            userCoupon.getIssuedAt(),
            userCoupon.getExpiresAt(),
            userCoupon.getUsedAt()
        );
    }
}
