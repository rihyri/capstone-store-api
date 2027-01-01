package com.sparta.store_api.domain.coupon.dto.request;

// 할인 계산 대상 1건
public record DiscountItem(Long productId, String category, int amount) {
}
