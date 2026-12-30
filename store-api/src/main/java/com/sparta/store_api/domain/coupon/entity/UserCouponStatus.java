package com.sparta.store_api.domain.coupon.entity;

public enum UserCouponStatus {
    AVAILABLE,      // 사용 가능
    NOT_STARTED,    // 발급은 받았지만 시작일 전
    USED,           // 사용 완료
    EXPIRED         // 기한 만료
}
