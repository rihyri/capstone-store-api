package com.sparta.store_api.domain.product;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sparta.store_api.domain.product.entity.ChangeReason;
import com.sparta.store_api.domain.product.entity.HistoryType;
import com.sparta.store_api.domain.product.entity.Product;
import com.sparta.store_api.domain.product.entity.ProductHistory;
import com.sparta.store_api.domain.product.entity.ProductStatus;
import com.sparta.store_api.domain.product.entity.Sku;
import com.sparta.store_api.domain.product.repository.ProductHistoryRepository;
import com.sparta.store_api.domain.product.repository.ProductRepository;
import com.sparta.store_api.domain.product.repository.SkuRepository;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
public class ProductPersistenceTest {

    @Autowired
    ProductRepository productRepository;

    @Autowired
    SkuRepository skuRepository;

    @Autowired
    ProductHistoryRepository historyRepository;

    @Autowired
    EntityManager em;

    private Product saveProduct() {
        Map<String, Object> option = Map.of(
          "색상", Map.of(
                "네이비", Map.of("사이즈", Map.of("M", 10, "L", 5))));
        return productRepository.save(Product.create(
            "무선 블루투스 마우스", 29900, "전자기기", "조용한 클릭",
            "https://img.dailymall.com/mouse.png", List.of("무선", "블루투스"), option));
    }

    @Test
    @DisplayName("상품, SKU 저장 후 JSON 컬럼과 SKU 코드가 그대로 조회된다.")
    void saveAndLoad() {

        Product product = saveProduct();
        Sku.create(product, "색상:네이비|사이즈:M", Map.of("색상", "네이비", "사이즈", "M"), 10);
        Sku.create(product, "색상:네이비|사이즈:L", Map.of("색상", "네이비", "사이즈", "L"), 5);
        em.flush();
        em.flush();

        Product found = productRepository.findById(product.getId()).orElseThrow();
        assertThat(found.getStatus()).isEqualTo(ProductStatus.ON_SALE);
        assertThat(found.getTags()).containsExactly("무선", "블루투스");
        assertThat(found.getOptionJson()).containsKey("색상");

        List<Sku> skus = skuRepository.findByProductIdOrderByIdAsc(product.getId());
        assertThat(skus).extracting(Sku::getSkuCode)
            .containsExactly("P%d-001".formatted(product.getId()), "P%d-002".formatted(product.getId()));
        assertThat(skus.get(0).getOptionValues()).containsEntry("사이즈", "M");
        assertThat(skus).allMatch(Sku::isActive);
    }

    @Test
    @DisplayName("같은 상품에 같은 옵션 조합(option_key) SKU는 중복 저장되지 않는다.")
    void duplicateOptionKey() {
        Product product = saveProduct();
        Sku.create(product, "색상:네이비|사이즈:M", Map.of("색상", "네이비", "사이즈", "M"), 10);
        em.flush();

        Sku duplicate = Sku.create(product, "색상:네이비|사이즈:M", Map.of("색상", "네이비", "사이즈", "M"), 3);

        assertThatThrownBy(() -> skuRepository.saveAndFlush(duplicate))
            .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("가격·재고 변경 이력이 저장된다.")
    void saveHistory() {

        Product product = saveProduct();
        Sku sku = Sku.create(product, Sku.DEFAULT_OPTION_KEYS, Map.of(), 10);
        em.flush();

        int beforePrice = product.changePrice(27900);
        int beforeStock = sku.changeStock(7);
        historyRepository.save(ProductHistory.price(product.getId(), beforePrice, 27900, 1L));
        historyRepository.save(ProductHistory.stock(product.getId(), sku.getId(), ChangeReason.ADMIN_UPDATE, beforeStock, 7, 1L));
        em.flush();
        em.clear();

        List<ProductHistory> histories = historyRepository.findByProductIdOrderByIdAsc(product.getId());
        assertThat(histories).extracting(ProductHistory::getType)
            .containsExactly(HistoryType.PRICE, HistoryType.STOCK);
        assertThat(histories.get(1).getBeforeValue()).isEqualTo(10);
        assertThat(histories.get(1).getAfterValue()).isEqualTo(7);
    }

    @Test
    @DisplayName("음수 재고로는 SKU를 만들거나 바꿀 수 없다.")
    void negativeStock() {

        Product product = saveProduct();
        Sku sku = Sku.create(product, Sku.DEFAULT_OPTION_KEYS, Map.of(), 1);

        assertThatThrownBy(() -> sku.changeStock(-1)).isInstanceOf(IllegalArgumentException.class);
    }
}
