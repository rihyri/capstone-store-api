package com.sparta.store_api.domain.order.entity;

import com.sparta.store_api.global.entity.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

// 주문 당시의 상품명, 옵션, 가격을 복사해 준다. (이후 상품이 바뀌어도 주문 내역은 그대로)
@Entity
@Table(name = "order_item")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OrderItem extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "sku_id", nullable = false)
    private Long skuId;

    @Column(name = "product_name", nullable = false, length = 100)
    private String productName;

    @Column(name = "option_key", nullable = false)
    private String optionKey;

    @Column(name = "unit_price", nullable = false)
    private int unitPrice;

    @Column(nullable = false)
    private int quantity;

    public static OrderItem create(Long productId, Long skuId, String productName, String optionKey,
                                    int unitPrice, int quantity) {
        OrderItem item = new OrderItem();
        item.productId = productId;
        item.skuId = skuId;
        item.productName = productName;
        item.optionKey = optionKey;
        item.unitPrice = unitPrice;
        item.quantity = quantity;
        return item;
    }

    public int getAmount() {
        return Math.multiplyExact(unitPrice, quantity);
    }

    void assignTo(Order order) {
        this.order = order;
    }
}
