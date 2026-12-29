package com.sparta.store_api.domain.coupon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.sparta.store_api.domain.coupon.entity.Coupon;
import com.sparta.store_api.domain.coupon.repository.CouponRepository;
import io.swagger.v3.core.util.Json;
import jakarta.persistence.EntityManager;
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
public class AdminCouponTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    CouponRepository couponRepository;

    @Autowired
    EntityManager em;

    private String adminToken;

    @BeforeEach
    void setUp() throws Exception {
        String body = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                {"email":"admin@dailymall.com","password":"Admin123!"}
                """))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();
        adminToken = JsonPath.read(body, "$.data.accessToken");
    }

    @Test
    @DisplayName("정액 + 발급일 기준 + 전체 대상")
    void fixedAmountFromIssueForAll() throws Exception {
        create("""
            "type": "FIXED_AMOUNT", "discountValue": 3000, "minOrderAmount": 10000,
            "expirationType": "DAYS_FROM_ISSUE", "validDays": 7,
            "targetType": "ALL"
            """)
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.type").value("FIXED_AMOUNT"))
            .andExpect(jsonPath("$.data.validDays").value(7))
            .andExpect(jsonPath("$.data.issuedQuantity").value(0))
            .andExpect(jsonPath("$.data.status").value("ACTIVE"));
    }

    @Test
    @DisplayName("정률 + 고정 기간 + 카테고리 대상")
    void percentageFixedPeriodForCategory() throws Exception {
        create("""
            "type": "PERCENTAGE", "discountValue": 15, "maxDiscount": 10000, "minOrderAmount": 20000,
            "expirationType": "FIXED_PERIOD",
            "startDate": "2027-01-01 00:00:00", "endDate": "2099-12-31 23:59:59",
            "targetType": "CATEGORY", "targetValue": "전자기기", "totalQuantity": 1000
            """)
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.maxDiscount").value(10000))
            .andExpect(jsonPath("$.data.endDate").value("2099-12-31 23:59:59"))
            .andExpect(jsonPath("$.data.targetValue").value("전자기기"))
            .andExpect(jsonPath("$.data.totalQuantity").value(1000));
    }

    @Test
    @DisplayName("정액 + 생성일 기준 + 상품 대상 : DB 에서 다시 읽어도 기간과 대상이 그대로다.")
    void fixedAmountFromCreationForProduct() throws Exception {

        Long productId = registerProduct();

        String body = create("""
            "type": "FIXED_AMOUNT", "discountValue": 5000, "minOrderAmount": 0,
            "expirationType": "DAYS_FROM_CREATION", "validDays": 30,
            "targetType": "PRODUCT", "targetValue": "%d"
            """.formatted(productId))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();

        em.flush();
        em.clear();

        Coupon coupon = couponRepository.findById(readId(body, "$.data.couponId")).orElseThrow();
        assertThat(coupon.getEndDate()).isEqualTo(coupon.getStartDate().plusDays(30));
        assertThat(coupon.getTargetValue()).isEqualTo(String.valueOf(productId));
        assertThat(coupon.getTotalQuantity()).isNull();
    }

    @Test
    @DisplayName("없는 상품을 대상으로 지정 → 404 NOT_FOUND_PRODUCT")
    void productNotFound() throws Exception {
        create("""
            "type": "FIXED_AMOUNT", "discountValue": 5000, "minOrderAmount": 0,
            "expirationType": "DAYS_FROM_ISSUE", "validDays": 7,
            "targetType": "PRODUCT", "targetValue": "999999999"
            """)
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.error.errorCode").value("NOT_FOUND_PRODUCT"));
    }

    @Test
    @DisplayName("정책 규칙 위반 → 400 INVALID_COUPON_POLICY, 이유를 메시지로 안내")
    void invalidPolicy() throws Exception {
        create("""
            "type": "PERCENTAGE", "discountValue": 15, "minOrderAmount": 0,
            "expirationType": "DAYS_FROM_ISSUE", "validDays": 7,
            "targetType": "ALL"
            """)
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.errorCode").value("INVALID_COUPON_POLICY"))
            .andExpect(jsonPath("$.error.errorMessage").value("정률 쿠폰은 최대 할인 금액이 필요합니다."));
    }

    @Test
    @DisplayName("필수 값 누락 → 400 VALIDATION_ERROR")
    void missingType() throws Exception {
        create("""
            "discountValue": 3000, "minOrderAmount": 0,
            "expirationType": "DAYS_FROM_ISSUE", "validDays": 7,
            "targetType": "ALL"
            """)
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.errorCode").value("VALIDATION_ERROR"));
    }

    private ResultActions create(String policyPart) throws Exception {
        return mockMvc.perform(post("/api/admin/coupons")
            .header("Authorization", "Bearer " + adminToken)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"name\": \"테스트 쿠폰\", " + policyPart + "}"));
    }

    private Long registerProduct() throws Exception {
        String body = mockMvc.perform(post("/api/admin/products")
            .header("Authorization", "Bearer " + adminToken)
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                    {"name": "무선 블루투스 마우스", "price": 29900, "category": "전자기기",
                     "description": "조용한 클릭", "imageUrl": "https://img.dailymall.com/mouse.png",
                     "tags": ["무선"], "stock": 10}
                    """))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        return readId(body, "$.data.productId");
    }

    private Long readId(String body, String path) {
        return ((Number) JsonPath.read(body, path)).longValue();
    }
}
