package com.sparta.store_api.domain.coupon.entity;

public enum ExpirationType {
    DAYS_FROM_CREATION,     // 쿠폰 생성일로부터 N일
    DAYS_FROM_ISSUE,        // 회원이 발급받은 날로부터 N일
    FIXED_PERIOD            // 시작일 ~ 종료일 고정
}
