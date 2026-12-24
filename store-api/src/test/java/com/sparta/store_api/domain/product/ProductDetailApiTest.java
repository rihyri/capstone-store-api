package com.sparta.store_api.domain.product;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sparta.store_api.domain.product.entity.Product;
import com.sparta.store_api.domain.product.entity.ProductStatus;
import com.sparta.store_api.domain.product.entity.Sku;
import com.sparta.store_api.domain.product.repository.ProductRepository;
import com.sparta.store_api.domain.product.repository.SkuRepository;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public class ProductDetailApiTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    ProductRepository productRepository;

    @Autowired
    SkuRepository skuRepository;

    @Test
    @DisplayName("재고 수량 대신 품절 / 품절 임박(5개 이하) / 구매 가능만 보여 준다")
    void stockStatusOnly() throws Exception {

        Product product = saveProductWithStocks(0, 3, 5, 6);

        detail(product.getId())
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.purchasable").value(true))
            .andExpect(jsonPath("$.data.skus[*].stockStatus",
                contains("SOLD_OUT", "LOW_STOCK", "LOW_STOCK", "AVAILABLE")))
            .andExpect(jsonPath("$.data.skus[0].stock").doesNotExist());
    }


    @Test
    @DisplayName("옵션 수정으로 비활성이 된 SKU는 상세에 나오지 않는다.")
    void hideInactiveSku() throws Exception {

        Product product = saveProductWithStocks(10, 10);
        product.getSkus().get(1).deactivate();

        detail(product.getId())
            .andExpect(jsonPath("$.data.skus.length()").value(1));
    }

    @Test
    @DisplayName("판매 종료 상품도 상세는 200, 상태는 DISCONTINUED, 구매 불가")
    void discontinuedIsVisible() throws Exception {

        Product product = saveProductWithStocks(10);
        product.changeStatus(ProductStatus.DISCONTINUED);

        detail(product.getId())
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("DISCONTINUED"))
            .andExpect(jsonPath("$.data.purchasable").value(false));
    }

    @Test
    @DisplayName("없는 상품 → 404 NOT_FOUND_PRODUCT")
    void notFound() throws Exception {
        detail(999_999L)
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.error.errorCode").value("NOT_FOUND_PRODUCT"));
    }

    private Product saveProductWithStocks(int... stocks) {

        Product product = productRepository.save(Product.create(
            "무선 블루투스 마우스", 29900, "전자기기", "조용한 클릭",
            "https://img.dailymall.com/mouse.png", List.of("무선"), null));

        for (int i = 0; i < stocks.length; i++) {
            String size = String.valueOf(i + 1);
            skuRepository.save(Sku.create(product, "사이즈:" + size, Map.of("사이즈", size), stocks[i]));
        }
        return product;
    }


    private ResultActions detail(Long productId) throws Exception {
        return mockMvc.perform(get("/api/products/{productId}", productId));
    }
}
