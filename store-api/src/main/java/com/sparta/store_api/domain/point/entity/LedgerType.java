package com.sparta.store_api.domain.point.entity;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum LedgerType {

    CHARGE(true),   // 충전
    EARN(true),     // 적립
    REFUND(true),   // 취소, 환불로 반환
    USE(false),      // 주문 결제에 사용
    EXPIRE(false);  // 유효기간 소멸

    private final boolean credit;
}
