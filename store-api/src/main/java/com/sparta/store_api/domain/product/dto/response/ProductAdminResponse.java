package com.sparta.store_api.domain.product.dto.response;

import com.sparta.store_api.domain.product.entity.Product;
import com.sparta.store_api.domain.product.entity.ProductStatus;
import com.sparta.store_api.domain.product.entity.Sku;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public record ProductAdminResponse (
    Long productId,
    String name,
    int price,
    String category,
    ProductStatus status,
    List<String> tags,
    List<SkuResponse> skus,
    LocalDateTime createdAt
) {

    public static ProductAdminResponse from(Product product) {
        return new ProductAdminResponse(
            product.getId(),
            product.getName(),
            product.getPrice(),
            product.getCategory(),
            product.getStatus(),
            product.getTags(),
            product.getSkus().stream().map(SkuResponse::from).toList(),
            product.getCreatedAt()
        );
    }

    public record SkuResponse(Long skuId, String skuCode, Map<String, String> optionValues,
                              int stock, boolean active) {

        public static SkuResponse from(Sku sku) {
            return new SkuResponse(sku.getId(), sku.getSkuCode(), sku.getOptionValues(), sku.getStock(), sku.isActive());
        }
    }
}
