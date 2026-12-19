package com.sparta.store_api.domain.product.entity;

import com.sparta.store_api.global.entity.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.springframework.security.core.parameters.P;

@Entity
@Table(name = "product_history")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ProductHistory extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "sku_id")
    private Long skuId;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private HistoryType type;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private ChangeReason reason;

    @Column(name = "before_value", nullable = false)
    private int beforeValue;

    @Column(name = "after_value", nullable = false)
    private int afterValue;

    @Column(name = "changed_by")
    private Long changedBy;

    public static ProductHistory price(Long productId, int before, int after, Long changedBy) {
        return of(productId, null, HistoryType.PRICE, ChangeReason.ADMIN_UPDATE, before, after, changedBy);
    }

    public static ProductHistory stock(Long productId, Long skuId, ChangeReason reason, int before, int after, Long changedBy) {
        return of(productId, skuId, HistoryType.STOCK, reason, before, after, changedBy);
    }

    private static ProductHistory of(Long productId, Long skuId, HistoryType type, ChangeReason reason, int before, int after, Long changedBy) {
        ProductHistory history = new ProductHistory();
        history.productId = productId;
        history.skuId = skuId;
        history.type = type;
        history.reason = reason;
        history.beforeValue = before;
        history.afterValue = after;
        history.changedBy = changedBy;
        return history;
    }
}
