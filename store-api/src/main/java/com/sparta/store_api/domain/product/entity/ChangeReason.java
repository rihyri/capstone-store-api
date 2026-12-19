package com.sparta.store_api.domain.product.entity;

public enum ChangeReason {
    ADMIN_UPDATE,  // 관리자 권한
    ORDER,         // 주문 재고 차감
    ORDER_CANCEL   // 취소 승인 재고 복구
}
