package com.sparta.store_api.domain.product;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sparta.store_api.domain.product.entity.Product;
import com.sparta.store_api.domain.product.entity.ProductStatus;
import com.sparta.store_api.domain.product.repository.ProductRepository;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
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
public class ProductListApiTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    ProductRepository productRepository;

    private String category;

    @BeforeEach
    void setUp() {
        category = "test-" + UUID.randomUUID().toString().substring(0, 8);
    }

    @Test
    @DisplayName("한 페이지에 20건, 나머지는 다음 페이지")
    void pageSize20() throws Exception {

        for (int i = 1; i <= 25; i ++) {
            saveProduct("상품" + i, 1000 * i);
        }

        list("LATEST", 0)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.content.length()").value(20))
            .andExpect(jsonPath("$.data.pageSize").value(20))
            .andExpect(jsonPath("$.data.totalElements").value(25))
            .andExpect(jsonPath("$.data.totalPages").value(2))
            .andExpect(jsonPath("$.data.isFirst").value(true))
            .andExpect(jsonPath("$.data.isLast").value(false));

        list("LATEST", 1)
            .andExpect(jsonPath("$.data.content.length()").value(5))
            .andExpect(jsonPath("$.data.isLast").value(true));
    }

    @Test
    @DisplayName("판매 종료 상품은 목록에서 빠지고, 일시 품절은 보인다.")
    void excludeDiscontinued() throws Exception {

        saveProduct("판매 중", 1000);
        saveProduct("일시 품절", 2000).changeStatus(ProductStatus.SOLD_OUT);
        saveProduct("판매 종료", 3000).changeStatus(ProductStatus.DISCONTINUED);

        list("LATEST", 0)
            .andExpect(jsonPath("$.data.totalElements").value(2))
            .andExpect(jsonPath("$.data.content[*].name", containsInAnyOrder("판매 중", "일시 품절")));
    }

    @Test
    @DisplayName("최신순 : 나중에 등록한 상품이 먼저")
    void sortLatest() throws Exception {

        saveProduct("첫째", 1000);
        saveProduct("둘째", 1000);
        saveProduct("셋째", 1000);

        list("LATEST", 0)
            .andExpect(jsonPath("$.data.content[*].name", contains("셋째", "둘째", "첫째")));
    }

    @Test
    @DisplayName("가격순 : 낮은 가격부터 / 높은 가격부터")
    void sortPrice() throws Exception {

        saveProduct("중간", 2000);
        saveProduct("비쌈", 3000);
        saveProduct("저렴", 1000);

        list("PRICE_ASC", 0)
            .andExpect(jsonPath("$.data.content[*].price", contains(1000, 2000, 3000)));
        list("PRICE_DESC", 0)
            .andExpect(jsonPath("$.data.content[*].price", contains(3000, 2000, 1000)));
    }

    @Test
    @DisplayName("판매량순 : 많이 팔린 상품부터")
    void sortSales() throws Exception {

        saveProduct("조금", 1000).increaseSalesCount(5);
        saveProduct("많이", 1000).increaseSalesCount(50);
        saveProduct("안팔림", 1000);

        list("SALES", 0)
            .andExpect(jsonPath("$.data.content[*].name", contains("많이", "조금", "안팔림")));
    }

    @Test
    @DisplayName("없는 정렬 값이나 음수 페이지 → 400 VALIDATION_ERROR")
    void invalidParams() throws Exception {

        list("CHEAPEST", 0)
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.errorCode").value("VALIDATION_ERROR"));
        list("LATEST", -1)
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.errorCode").value("VALIDATION_ERROR"));
    }

    private Product saveProduct(String name, int price) {
        return productRepository.save(Product.create(
            name, price, category, "설명", "https://img.dailymall.com/p.png", List.of("테스트"), null
        ));
    }

    private ResultActions list(String sort, int page) throws Exception {
        return mockMvc.perform(get("/api/products")
            .param("category", category)
            .param("sort", sort)
            .param("page", String.valueOf(page)));
    }
}
