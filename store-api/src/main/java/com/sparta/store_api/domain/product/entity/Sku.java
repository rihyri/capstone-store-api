package com.sparta.store_api.domain.product.entity;

import com.sparta.store_api.global.entity.BaseTimeEntity;
import com.sparta.store_api.global.exception.BusinessException;
import com.sparta.store_api.global.exception.ErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "sku")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Sku extends BaseTimeEntity {

    public static final String DEFAULT_OPTION_KEYS = "DEFAULT";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(name = "sku_code", nullable = false, unique = true, length = 30)
    private String skuCode;

    @Column(name = "option_key", nullable = false)
    private String optionKey;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "option_values", nullable = false)
    private Map<String, String> optionValues = new LinkedHashMap<>();

    @Column(nullable = false)
    private int stock;

    @Column(name = "is_active", nullable = false)
    private boolean active;

    public static Sku create(Product product, String optionKey, Map<String, String> optionValues, int stock) {
        validateStock(stock);
        Sku sku = new Sku();
        sku.product = product;
        sku.skuCode = product.nextSkuCode();
        sku.optionKey = optionKey;
        sku.optionValues = new LinkedHashMap<>(optionValues);
        sku.stock = stock;
        sku.active = true;
        product.addSku(sku);
        return sku;
    }

    // 변경 이력 기록
    public int changeStock(int newStock) {
        validateStock(newStock);
        int before = this.stock;
        this.stock = newStock;
        return before;
    }

    public void deactivate() {
        this.active = false;
    }

    public void activate() {
        this.active = true;
    }

    private static void validateStock(int stock) {

        if (stock < 0) {
            throw new IllegalArgumentException("재고는 0 이상이어야 합니다.");
        }
    }

    // 주문 차감
    public int decreaseStock(int quantity) {

        if (quantity <= 0) {
            throw new IllegalArgumentException("주문 수량은 0보다 커야 합니다.");
        }

        if (!active || product.getStatus() != ProductStatus.ON_SALE) {
            throw new BusinessException(ErrorCode.PRODUCT_NOT_PURCHASABLE);
        }

        if (stock < quantity) {
            throw new BusinessException(ErrorCode.OUT_OF_STOCK);
        }

        return changeStock(stock - quantity);
    }
}
