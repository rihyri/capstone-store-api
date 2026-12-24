package com.sparta.store_api.domain.point.entity;

public enum PointType {
    CHARGE,     // 충전 포인트 (유효기간 없음)
    EARN,       // 적립 포인트 (구매 확정 1%, 1년 뒤 소멸)
    EVENT       // 이벤트 포인트 (관리자 지급)
}
