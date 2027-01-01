package com.sparta.store_api.domain.order.entity;

public enum OrderStatus {
    ORDER_PLACED,               // 주문 접수
    PAYMENT_COMPLETED,          // 결제 완료 (주문 확정)
    SHIPPING_PENDING,           // 배송 준비 중
    IN_TRANSIT,                 // 배송 중
    DELIVERED,                  // 배송 완료
    PURCHASE_CONFIRMED,         // 구매 확정
    CANCELLATION_REQUESTED,     // 취소 신청
    CANCELLATION_APPROVED       // 취소 승인
}
