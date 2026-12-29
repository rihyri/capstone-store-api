package com.sparta.store_api.domain.coupon.dto.response;

import com.sparta.store_api.domain.coupon.entity.Coupon;
import com.sparta.store_api.domain.coupon.entity.CouponStatus;
import com.sparta.store_api.domain.coupon.entity.CouponTargetType;
import com.sparta.store_api.domain.coupon.entity.CouponType;
import com.sparta.store_api.domain.coupon.entity.ExpirationType;
import java.time.LocalDateTime;

public record CouponAdminResponse(
    Long couponId,
    String name,
    CouponType type,
    int discountValue,
    Integer maxDiscount,
    int minOrderAmount,
    ExpirationType expirationType,
    Integer validDays,
    LocalDateTime startDate,
    LocalDateTime endDate,
    CouponTargetType targetType,
    String targetValue,
    Integer totalQuantity,
    int issuedQuantity,
    CouponStatus status,
    LocalDateTime createdAt
) {
    public static CouponAdminResponse from (Coupon coupon) {
        return new CouponAdminResponse(
            coupon.getId(),
            coupon.getName(),
            coupon.getType(),
            coupon.getDiscountValue(),
            coupon.getMaxDiscount(),
            coupon.getMinOrderAmount(),
            coupon.getExpirationType(),
            coupon.getValidDays(),
            coupon.getStartDate(),
            coupon.getEndDate(),
            coupon.getTargetType(),
            coupon.getTargetValue(),
            coupon.getTotalQuantity(),
            coupon.getIssuedQuantity(),
            coupon.getStatus(),
            coupon.getCreatedAt()
        );
    }
}
