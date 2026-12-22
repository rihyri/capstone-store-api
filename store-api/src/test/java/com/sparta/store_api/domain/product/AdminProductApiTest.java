package com.sparta.store_api.domain.product;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.assertj.core.api.Assertions.tuple;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import com.jayway.jsonpath.JsonPath;
import com.sparta.store_api.domain.product.entity.HistoryType;
import com.sparta.store_api.domain.product.entity.Product;
import com.sparta.store_api.domain.product.entity.ProductHistory;
import com.sparta.store_api.domain.product.entity.Sku;
import com.sparta.store_api.domain.product.repository.ProductHistoryRepository;
import com.sparta.store_api.domain.product.repository.SkuRepository;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public class AdminProductApiTest {

    private static final String ADMIN_EMAIL = "admin@dailymall.com";
    private static final String ADMIN_PASSWORD = "Admin123!";

    @Autowired MockMvc mockMvc;
    @Autowired SkuRepository skuRepository;
    @Autowired ProductHistoryRepository historyRepository;

    private String adminToken;

    @BeforeEach
    void setUp() throws Exception {

        String body = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                {"email":"%s","password":"%s"}
                """.formatted(ADMIN_EMAIL, ADMIN_PASSWORD)))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();
        adminToken = JsonPath.read(body, "$.data.accessToken");
    }

    @Test
    @DisplayName("옵션 JSON으로 SKU가 자동 생성되고 SKU 별 재고가 저장된다.")
    void registerWithOptions() throws Exception {

        String body = register("""
                "options": {"색상": {"네이비": {"사이즈": {"M": 10, "L": 5}}, "블랙": {"사이즈": {"M": 20}}}}
                """)
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.status").value("ON_SALE"))
            .andExpect(jsonPath("$.data.skus[0].optionValues['색상']").value("네이비"))
            .andExpect(jsonPath("$.data.skus[0].optionValues['사이즈']").value("M"))
            .andReturn().getResponse().getContentAsString();

        Long productId = ((Number) JsonPath.read(body, "$.data.productId")).longValue();

        List<Sku> skus = skuRepository.findByProductIdOrderByIdAsc(productId);

        assertThat(skus).extracting(Sku::getSkuCode).containsExactly(
            "P%d-001".formatted(productId), "P%d-002".formatted(productId), "P%d-003".formatted(productId));
        assertThat(skus).extracting(Sku::getStock).containsExactly(10, 5, 20);

        List<ProductHistory> histories = historyRepository.findByProductIdOrderByIdAsc(productId);
        assertThat(histories).hasSize(3)
            .allMatch(h -> h.getType() == HistoryType.STOCK && h.getBeforeValue() == 0);
    }

    @Test
    @DisplayName("옵션이 없으면 stock으로 DEFAULT SKU 하나가 생성된다.")
    void registerWithoutOptions() throws Exception {
        register("\"stock\": 30")
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.skus.length()").value(1))
            .andExpect(jsonPath("$.data.skus[0].stock").value(30));
    }

    @Test
    @DisplayName("옵션 형식이 틀리면 400 INVALID_PRODUCT_OPTION")
    void invalidOption() throws Exception {
        register("\"options\": {\"색상\": {\"네이비\": 10.5}}")
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.errorCode").value("INVALID_PRODUCT_OPTION"));
    }

    @Test
    @DisplayName("옵션과 stock을 함께 보내면 400 INVALID_PRODUCT_OPTION")
    void optionWithStock() throws Exception {
        register("\"options\": {\"색상\": {\"네이비\": 10}}, \"stock\": 5")
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.errorCode").value("INVALID_PRODUCT_OPTION"));
    }

    @Test
    @DisplayName("필수 값이 빠지면 400 VALIDATION_ERROR")
    void missingName() throws Exception {
        mockMvc.perform(post("/api/admin/products")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"price": 29900, "category": "전자기기", "description": "설명",
                     "imageUrl": "https://img.dailymall.com/a.png", "tags": ["무선"], "stock": 1}
                    """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.errorCode").value("VALIDATION_ERROR"));
    }

    // 공통 필드 + 테스트별 옵션/재고 부분만 바꿔 끼운다.
    private ResultActions register(String optionPart) throws Exception {
        return mockMvc.perform(post("/api/admin/products")
            .header("Authorization", "Bearer " + adminToken)
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {"name": "무선 블루투스 마우스", "price": 29900, "category": "전자기기",
                 "description": "조용한 클릭", "imageUrl": "https://img.dailymall.com/mouse.png",
                 "tags": ["무선", "블루투스"], %s}
                """.formatted(optionPart)));
    }

    @Test
    @DisplayName("옵션 수정 : 유지 SKU 재고 갱신, 빠진 SKU 비활성, 새 조합 SKU 생성, 가격은 PRICE 이력")
    void updateSyncsSkus() throws Exception {

        Long productId = registerAndGetId("""
            "options": {"색상": {"네이비": {"사이즈": {"M": 10, "L": 5}}}}
            """);

        update(productId, 27900, """
            "options": {"색상": {"네이비": {"사이즈": {"M": 7}}, "블랙": {"사이즈": {"M": 20}}}}
            """)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.price").value(27900))
            .andExpect(jsonPath("$.data.skus.length()").value(3));

        List<Sku> skus = skuRepository.findByProductIdOrderByIdAsc(productId);

        assertThat(skus).extracting(Sku::getOptionKey, Sku::getStock, Sku::isActive).containsExactly(
            tuple("색상:네이비|사이즈:M", 7, true),
            tuple("색상:네이비|사이즈:L", 5, false),
            tuple("색상:블랙|사이즈:M", 20, true));
        assertThat(skus.get(2).getSkuCode()).isEqualTo("P%d-003".formatted(productId));

        List<ProductHistory> histories = historyRepository.findByProductIdOrderByIdAsc(productId);
        assertThat(histories).filteredOn(h -> h.getType() == HistoryType.PRICE)
            .singleElement()
            .satisfies(h -> {
                assertThat(h.getSkuId()).isNull();
                assertThat(h.getBeforeValue()).isEqualTo(29900);
                assertThat(h.getAfterValue()).isEqualTo(27900);
            });

        assertThat(histories).filteredOn(h -> h.getType() == HistoryType.STOCK).hasSize(4);
    }

    @Test
    @DisplayName("빠졌던 조합이 다시 들어오면 같은 SKU를 재활성화하고, 그대로인 가격-재고는 이력을 남기지 않는다.")
    void reactivateAndNoHistoryWhenUnchanged() throws Exception {

        Long productId = registerAndGetId("""
               "options": {"사이즈": {"M": 10, "L": 5}}
            """);

        update(productId, 29900, "\"options\": {\"사이즈\": {\"M\": 10}}").andExpect(status().isOk());
        update(productId, 29900, "\"options\": {\"사이즈\": {\"M\": 10, \"L\": 3}}").andExpect(status().isOk());

        List<Sku> skus = skuRepository.findByProductIdOrderByIdAsc(productId);
        assertThat(skus).hasSize(2);

        Sku large = skus.get(1);
        assertThat(large.getSkuCode()).isEqualTo("P%d-002".formatted(productId));
        assertThat(large.isActive()).isTrue();
        assertThat(large.getStock()).isEqualTo(3);

        List<ProductHistory> histories = historyRepository.findByProductIdOrderByIdAsc(productId);
        Long mediumId = skus.get(0).getId();

        assertThat(histories).filteredOn(h -> mediumId.equals(h.getSkuId())).hasSize(1);
        assertThat(histories).filteredOn(h -> h.getType() == HistoryType.PRICE).isEmpty();
    }

    @Test
    @DisplayName("없는 상품 수정 → 404 NOT_FOUND_PRODUCT")
    void updateNotFound() throws Exception {
        update(999_999L, 29900, "\"stock\": 1")
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.error.errorCode").value("NOT_FOUND_PRODUCT"));
    }

    private Long registerAndGetId(String optionPart) throws Exception {
        String body = register(optionPart)
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.data.productId")).longValue();
    }

    private ResultActions update(Long productId, int price, String optionPart) throws Exception {
        return mockMvc.perform(put("/api/admin/products/{productId}", productId)
            .header("Authorization", "Bearer " + adminToken)
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {"name": "무선 블루투스 마우스", "price": %d, "category": "전자기기",
                 "description": "조용한 클릭", "imageUrl": "https://img.dailymall.com/mouse.png",
                 "tags": ["무선", "블루투스"], %s}
                """.formatted(price, optionPart)));
    }
}
