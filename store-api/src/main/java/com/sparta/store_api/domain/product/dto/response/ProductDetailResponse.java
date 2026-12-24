package com.sparta.store_api.domain.product.dto.response;

import com.sparta.store_api.domain.product.entity.Product;
import com.sparta.store_api.domain.product.entity.ProductStatus;
import com.sparta.store_api.domain.product.entity.Sku;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public record ProductDetailResponse(
    Long productId,
    String name,
    int price,
    String category,
    String description,
    String imageUrl,
    List<String> tags,
    ProductStatus status,
    boolean purchasable,
    List<SkuOption> skus,
    LocalDateTime createdAt
) {

    public static ProductDetailResponse from(Product product) {
        return new ProductDetailResponse(
            product.getId(),
            product.getName(),
            product.getPrice(),
            product.getCategory(),
            product.getDescription(),
            product.getImageUrl(),
            product.getTags(),
            product.getStatus(),
            product.getStatus() == ProductStatus.ON_SALE,
            product.getActiveSkus().stream().map(SkuOption::from).toList(),
            product.getCreatedAt()
        );
    }

    public record SkuOption(Long skuId, Map<String, String> optionValues, StockStatus stockStatus) {

        public static SkuOption from(Sku sku) {
            return new SkuOption(sku.getId(), sku.getOptionValues(), StockStatus.of(sku.getStock()));
        }
    }
}
