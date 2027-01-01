package com.sparta.store_api.domain.order;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import com.sparta.store_api.domain.product.dto.request.SkuQuantity;
import com.sparta.store_api.domain.product.dto.response.SoldItem;
import com.sparta.store_api.domain.product.entity.ChangeReason;
import com.sparta.store_api.domain.product.entity.Product;
import com.sparta.store_api.domain.product.entity.ProductHistory;
import com.sparta.store_api.domain.product.entity.ProductStatus;
import com.sparta.store_api.domain.product.entity.Sku;
import com.sparta.store_api.domain.product.repository.ProductHistoryRepository;
import com.sparta.store_api.domain.product.repository.ProductRepository;
import com.sparta.store_api.domain.product.repository.SkuRepository;
import com.sparta.store_api.domain.product.service.ProductService;
import com.sparta.store_api.global.exception.BusinessException;
import com.sparta.store_api.global.exception.ErrorCode;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class StockDeductionTest {

    private static final Long USER_ID = 1L;

    @Autowired
    ProductService productService;

    @Autowired
    ProductRepository productRepository;

    @Autowired
    SkuRepository skuRepository;

    @Autowired
    ProductHistoryRepository historyRepository;

    @Autowired
    EntityManager em;

    private Product product;
    private Sku medium;
    private Sku large;

    @BeforeEach
    void setUp() {
        product = productRepository.save(Product.create("마우스", 29900, "전자기기", "설명",
            "https://img.dailymall.com/mouse.png", List.of("무선"), Map.of("사이즈", Map.of("M", 10, "L", 5))));
        medium = skuRepository.save(Sku.create(product, "사이즈:M", Map.of("사이즈", "M"), 10));
        large = skuRepository.save(Sku.create(product, "사이즈:L", Map.of("사이즈", "L"), 5));
        em.flush();
    }

    @Test
    @DisplayName("재고 차감 : 같은 SKU는 수량을 합치고, ORDER 이력과 주문용 상품 정보를 남긴다.")
    void deduct() {

        List<SoldItem> soldItems = productService.deductStock(USER_ID, List.of(
            new SkuQuantity(large.getId(), 5),
            new SkuQuantity(medium.getId(), 2),
            new SkuQuantity(medium.getId(), 1)));

        em.flush();
        em.clear();

        assertThat(soldItems)
            .extracting(SoldItem::skuId, SoldItem::unitPrice, SoldItem::quantity)
            .containsExactly(tuple(medium.getId(), 29900, 3), tuple(large.getId(), 29900, 5));

        assertThat(skuRepository.findByProductIdOrderByIdAsc(product.getId()))
            .extracting(Sku::getStock).containsExactly(7, 0);

        assertThat(historyRepository.findByProductIdOrderByIdAsc(product.getId()))
            .extracting(ProductHistory::getReason, ProductHistory::getBeforeValue, ProductHistory::getAfterValue)
            .containsExactly(tuple(ChangeReason.ORDER, 10, 7), tuple(ChangeReason.ORDER, 5, 0));
    }

    @Test
    @DisplayName("재고보다 많이 주문 → OUT_OF_STOCK")
    void outOfStock() {
        assertFails(large.getId(), 6, ErrorCode.OUT_OF_STOCK);
    }

    @Test
    @DisplayName("판매 종료 상품 → PRODUCT_NOT_PURCHSABLE")
    void discontinued() {
        product.changeStatus(ProductStatus.DISCONTINUED);
        assertFails(medium.getId(), 1, ErrorCode.PRODUCT_NOT_PURCHASABLE);
    }

    @Test
    @DisplayName("비활성 SKU → PRODUCT_NOT_PURCHSABLE")
    void inactiveSku() {
        medium.deactivate();
        assertFails(medium.getId(), 1, ErrorCode.PRODUCT_NOT_PURCHASABLE);
    }

    @Test
    @DisplayName("없는 SKU → NOT_FOUND_SKU")
    void skuNotFound() {
        assertFails(999_999_999L, 1, ErrorCode.NOT_FOUND_SKU);
    }

    private void assertFails(Long skuId, int quantity, ErrorCode expected) {
        assertThatThrownBy(() -> productService.deductStock(USER_ID, List.of(new SkuQuantity(skuId, quantity))))
            .isInstanceOfSatisfying(BusinessException.class,
                e -> assertThat(e.getErrorCode()).isEqualTo(expected));
    }
}

