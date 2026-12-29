package com.sparta.store_api.domain.coupon.dto.request;

import com.sparta.store_api.domain.coupon.entity.CouponTargetType;
import com.sparta.store_api.domain.coupon.entity.CouponType;
import com.sparta.store_api.domain.coupon.entity.ExpirationType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

public record CouponCreateRequest(

    @NotBlank(message = "쿠폰 이름은 필수입니다.")
    @Size(max = 100, message = "쿠폰 이름은 100자 이하입니다.")
    String name,

    @NotNull(message = "쿠폰 종류는 필수입니다.")
    CouponType type,

    @NotNull(message = "할인 값은 필수입니다.")
    @Positive(message = "할인 값은 0보다 커야 합니다.")
    Integer discountValue,

    @Positive(message = "최대 할인 금액은 0보다 커야 합니다.")
    Integer maxDiscount,

    @NotNull(message = "최소 주문 금액은 필수입니다.")
    @PositiveOrZero(message = "최소 주문 금액은 0 이상입니다.")
    Integer minOrderAmount,

    @NotNull(message = "유효 기한 종류는 필수입니다.")
    ExpirationType expirationType,

    @Positive(message = "유효 일수는 0보다 커야 합니다.")
    @Max(value = 3650, message = "유효 일수는 3650일 이하입니다.")
    Integer validDays,

    LocalDateTime startDate,
    LocalDateTime endDate,

    @NotNull(message = "적용 대상은 필수입니다.")
    CouponTargetType targetType,

    // CATEGORY : 카테고리 이름, PRODUCT : 상품 ID, ALL : 비움
    @Size(max = 50, message = "적용 대상 값은 50자 이하입니다.")
    String targetValue,

    @Positive(message = "총 발급 수량은 0보다 커야 합니다.")
    Integer totalQuantity
) {
}