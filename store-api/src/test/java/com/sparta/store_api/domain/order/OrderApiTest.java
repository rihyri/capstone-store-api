package com.sparta.store_api.domain.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.sparta.store_api.domain.coupon.entity.Coupon;
import com.sparta.store_api.domain.coupon.entity.CouponTargetType;
import com.sparta.store_api.domain.coupon.entity.CouponType;
import com.sparta.store_api.domain.coupon.entity.ExpirationType;
import com.sparta.store_api.domain.coupon.entity.UserCoupon;
import com.sparta.store_api.domain.coupon.repository.CouponRepository;
import com.sparta.store_api.domain.coupon.repository.UserCouponRepository;
import com.sparta.store_api.domain.order.entity.Order;
import com.sparta.store_api.domain.order.repository.OrderRepository;
import com.sparta.store_api.domain.point.service.PointService;
import com.sparta.store_api.domain.product.entity.Product;
import com.sparta.store_api.domain.product.entity.Sku;
import com.sparta.store_api.domain.product.repository.ProductRepository;
import com.sparta.store_api.domain.product.repository.SkuRepository;
import jakarta.persistence.EntityManager;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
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
class OrderApiTest {

    private static final String PASSWORD = "Test123!";

    @Autowired
    MockMvc mockMvc;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private SkuRepository skuRepository;

    @Autowired
    private CouponRepository couponRepository;

    @Autowired
    private UserCouponRepository userCouponRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private PointService pointService;

    @Autowired
    private EntityManager em;

    private Long userId;
    private String token;
    private Product product;
    private Sku sku;

    @BeforeEach
    void setUp() throws Exception {
        String email = "ord-" + UUID.randomUUID().toString().substring(0, 8) + "@dailymall.com";
        String signupBody = mockMvc.perform(
                post("/api/users").contentType(MediaType.APPLICATION_JSON).content("""
                    {"email":"%s","password":"%s","passwordConfirm":"%s","name":"테스트","phone":"010-1234-5678"}
                    """.formatted(email, PASSWORD, PASSWORD)))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        userId = ((Number) JsonPath.read(signupBody, "$.data.userId")).longValue();

        String loginBody = mockMvc.perform(
                post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                    {"email":"%s","password":"%s"}
                    """.formatted(email, PASSWORD)))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();
        token = JsonPath.read(loginBody, "$.data.accessToken");

        product = productRepository.save(Product.create("마우스", 10000, "전자기기", "설명",
            "https://img.dailymall.com/mouse.png", List.of("무선"), null));
        sku = skuRepository.save(Sku.create(product, Sku.DEFAULT_OPTION_KEYS, Map.of(), 10));
    }

    @Test
    @DisplayName("쿠폰과 포인트로 주문 → 201 PAYMENT_COMPLETED, 재고 · 쿠폰 · 포인트에 모두 반영")
    void orderWithCoupon() throws Exception {

        pointService.charge(userId, 50000);
        Long userCouponId = issueCoupon(3000);

        // 10,000 x 2 - 3,000 = 17,000
        String body = order(2, userCouponId)
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.status").value("PAYMENT_COMPLETED"))
            .andExpect(jsonPath("$.data.totalAmount").value(20000))
            .andExpect(jsonPath("$.data.discountAmount").value(3000))
            .andExpect(jsonPath("$.data.paidPoint").value(17000))
            .andExpect(jsonPath("$.data.items.length()").value(1))
            .andReturn().getResponse().getContentAsString();
        Long orderId = ((Number) JsonPath.read(body, "$.data.orderId")).longValue();
        em.flush();
        em.clear();

        assertThat(skuRepository.findById(sku.getId()).orElseThrow().getStock()).isEqualTo(8);
        assertThat(productRepository.findById(product.getId()).orElseThrow().getSalesCount()).isEqualTo(2);
        assertThat(pointService.getMyPoint(userId).balance()).isEqualTo(33000);
        assertThat(userCouponRepository.findById(userCouponId).orElseThrow().getOrderId()).isEqualTo(orderId);

        Order order = orderRepository.findById(orderId).orElseThrow();
        assertThat(order.getItems()).hasSize(1);
        assertThat(order.getHistories()).hasSize(2);
    }

    @Test
    @DisplayName("쿠폰으로 0원이 되면 포인트가 없어도 주문된다.")
    void freeOrder() throws Exception {
        order(1, issueCoupon(10000))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.status").value("PAYMENT_COMPLETED"))
            .andExpect(jsonPath("$.data.paidPoint").value(0));
    }

    @Test
    @DisplayName("포인트 부족 → 409 INSUFFICIENT_POINT")
    void insufficientPoint() throws Exception {
        order(1, null)
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.error.errorCode").value("INSUFFICIENT_POINT"));
    }

    @Test
    @DisplayName("수량 0 → 400 VALIDATION_ERROR")
    void invalidQuantity() throws Exception {
        order(0, null)
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.errorCode").value("VALIDATION_ERROR"));
    }


    private ResultActions order(int quantity, Long userCouponId) throws Exception {
        return mockMvc.perform(post("/api/orders")
            .header("Authorization", "Bearer " + token)
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {"orderKey": "%s", "items": [{"skuId": %d, "quantity": %d}], "userCouponId": %s,
                 "receiverName": "김르탄", "receiverPhone": "010-1234-5678", "address": "서울시 강남구"}
                """.formatted(UUID.randomUUID(), sku.getId(), quantity, userCouponId)));
    }

    private Long issueCoupon(int discount) {
        Coupon coupon = couponRepository.save(Coupon.builder()
            .name("테스트 쿠폰")
            .type(CouponType.FIXED_AMOUNT)
            .discountValue(discount)
            .minOrderAmount(0)
            .expirationType(ExpirationType.DAYS_FROM_ISSUE)
            .validDays(7)
            .targetType(CouponTargetType.ALL)
            .build());
        return userCouponRepository.save(UserCoupon.issue(coupon, userId, LocalDateTime.now())).getId();
    }
}
