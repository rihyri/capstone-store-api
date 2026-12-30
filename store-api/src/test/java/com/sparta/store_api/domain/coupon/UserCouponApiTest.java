package com.sparta.store_api.domain.coupon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
import jakarta.persistence.EntityManager;
import java.time.LocalDateTime;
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
class UserCouponApiTest {

    private static final String PASSWORD = "Test123!";

    @Autowired
    MockMvc mockMvc;

    @Autowired
    CouponRepository couponRepository;

    @Autowired
    UserCouponRepository userCouponRepository;

    @Autowired
    EntityManager em;

    private final LocalDateTime now = LocalDateTime.now();
    private Long userId;
    private String token;

    @BeforeEach
    void setUp() throws Exception {
        String email = "cpn-" + UUID.randomUUID().toString().substring(0, 8) + "@dailymall.com";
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
    }

    @Test
    @DisplayName("쿠폰 발급 → 201, 발급 수량 1 증가, 내 쿠폰에 사용 가능으로 조회")
    void issueAndList() throws Exception {

        Coupon coupon = couponRepository.save(daysFromIssue().totalQuantity(10).build());

        issue(coupon.getId())
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.couponId").value(coupon.getId()))
            .andExpect(jsonPath("$.data.status").value("AVAILABLE"));
        flushAndClear();

        assertThat(couponRepository.findById(coupon.getId()).orElseThrow().getIssuedQuantity()).isEqualTo(1);

        myCoupons()
            .andExpect(jsonPath("$.data.length()").value(1))
            .andExpect(jsonPath("$.data[0].name").value("테스트 쿠폰"))
            .andExpect(jsonPath("$.data[0].status").value("AVAILABLE"))
            .andExpect(jsonPath("$.data[0].usable").value(true));
    }

    @Test
    @DisplayName("만료된 쿠폰은 목록에 남고 사용 불가로 표시된다.")
    void expiredIsNotUsable() throws Exception {

        Coupon coupon = couponRepository.save(daysFromIssue().build());

        userCouponRepository.save(UserCoupon.issue(coupon, userId, now.minusDays(8)));
        flushAndClear();

        myCoupons()
            .andExpect(jsonPath("$.data.length()").value(1))
            .andExpect(jsonPath("$.data[0].status").value("EXPIRED"))
            .andExpect(jsonPath("$.data[0].usable").value(false));
    }

    @Test
    @DisplayName("시작일 전 쿠폰도 발급되지만 사용 불가로 표시된다.")
    void notStartedIsNotUsable() throws Exception {

        Coupon coupon = couponRepository.save(coupon()
            .expirationType(ExpirationType.FIXED_PERIOD)
            .startDate(now.plusDays(1)).endDate(now.plusDays(10))
            .build());

        issue(coupon.getId())
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.status").value("NOT_STARTED"))
            .andExpect(jsonPath("$.data.usable").value(false));
    }

    @Test
    @DisplayName("같은 쿠폰을 다시 발급 → 409 ALREADY_ISSUED_COUPON")
    void duplicateIssue() throws Exception {

        Coupon coupon = couponRepository.save(daysFromIssue().build());
        issue(coupon.getId()).andExpect(status().isCreated());

        issue(coupon.getId())
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.error.errorCode").value("ALREADY_ISSUED_COUPON"));
    }

    @Test
    @DisplayName("다른 회원이 마지막 1장을 받아 간 뒤 발급 → 409 COUPON_SOLD_OUT")
    void soldOut() throws Exception {

        Coupon coupon = couponRepository.save(daysFromIssue().totalQuantity(1).build());
        userCouponRepository.save(UserCoupon.issue(coupon, userId + 1, now));

        issue(coupon.getId())
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.error.errorCode").value("COUPON_SOLD_OUT"));
    }

    @Test
    @DisplayName("없는 쿠폰 발급 → 404 NOT_FOUND_COUPON")
    void couponNotFound() throws Exception {
        issue(999_999_999L)
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.error.errorCode").value("NOT_FOUND_COUPON"));
    }

    private ResultActions issue(Long couponId) throws Exception {
        return mockMvc.perform(post("/api/coupons/{couponId}/issue", couponId)
            .header("Authorization", "Bearer " + token));
    }

    private ResultActions myCoupons() throws Exception {
        return mockMvc.perform(get("/api/users/me/coupons").header("Authorization", "Bearer " + token))
            .andExpect(status().isOk());
    }

    private Coupon.CouponBuilder coupon() {
        return Coupon.builder()
            .name("테스트 쿠폰")
            .type(CouponType.FIXED_AMOUNT)
            .discountValue(3000)
            .minOrderAmount(0)
            .targetType(CouponTargetType.ALL);
    }

    private Coupon.CouponBuilder daysFromIssue() {
        return coupon().expirationType(ExpirationType.DAYS_FROM_ISSUE).validDays(7);
    }

    private void flushAndClear() {
        em.flush();
        em.clear();
    }
}
