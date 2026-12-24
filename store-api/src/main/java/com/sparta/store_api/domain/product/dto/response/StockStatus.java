package com.sparta.store_api.domain.product.dto.response;

// 고객에게 보여 주는 재고 상태
public enum StockStatus {

    AVAILABLE,  // 구매 가능
    LOW_STOCK,  // 품절 임박 (5개 이하)
    SOLD_OUT;   // 품절

    private static final int LOW_STOCK_THRESHOLD = 5;

    public static StockStatus of(int stock) {

        if (stock == 0) {
            return SOLD_OUT;
        }

        if (stock <= LOW_STOCK_THRESHOLD) {
            return LOW_STOCK;
        }

        return AVAILABLE;
    }
}
