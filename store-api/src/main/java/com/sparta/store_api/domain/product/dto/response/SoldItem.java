package com.sparta.store_api.domain.product.dto.response;

import com.sparta.store_api.domain.product.entity.Product;
import com.sparta.store_api.domain.product.entity.Sku;

public record SoldItem(
    Long productId,
    Long skuId,
    String productName,
    String category,
    String optionKey,
    int unitPrice,
    int quantity
) {
    public int amount() {
        return Math.multiplyExact(unitPrice, quantity);
    }

    public static SoldItem of(Sku sku, int quantity) {
        Product product = sku.getProduct();
        return new SoldItem(
            product.getId(),
            sku.getId(),
            product.getName(),
            product.getCategory(),
            sku.getOptionKey(),
            product.getPrice(),
            quantity
        );
    }
}
