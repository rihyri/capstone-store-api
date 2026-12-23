package com.sparta.store_api.domain.product.dto.response;

import com.sparta.store_api.domain.product.entity.Product;
import com.sparta.store_api.domain.product.entity.ProductStatus;
import java.time.LocalDateTime;

public record ProductSummaryResponse(
    Long productId,
    String name,
    int price,
    String category,
    String imageUrl,
    ProductStatus status,
    LocalDateTime createdAt
) {
    public static ProductSummaryResponse from (Product product) {
        return new ProductSummaryResponse(
            product.getId(),
            product.getName(),
            product.getPrice(),
            product.getCategory(),
            product.getImageUrl(),
            product.getStatus(),
            product.getCreatedAt()
        );
    }
}
