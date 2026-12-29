package com.sparta.store_api.domain.coupon.entity;

public enum CouponTargetType {
    ALL,        // 전체 상품
    CATEGORY,   // targetValue = 카테고리 이름
    PRODUCT     // targetValue = 상품 ID
}
