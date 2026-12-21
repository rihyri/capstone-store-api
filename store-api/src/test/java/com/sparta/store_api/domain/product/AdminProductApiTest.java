package com.sparta.store_api.domain.product;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.sparta.store_api.domain.product.entity.HistoryType;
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
}
