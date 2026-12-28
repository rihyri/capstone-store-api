package com.sparta.store_api.domain.point;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.sparta.store_api.domain.point.entity.PointCharge;
import com.sparta.store_api.domain.point.entity.PointLedger;
import com.sparta.store_api.domain.point.repository.PointChargeRepository;
import com.sparta.store_api.domain.point.repository.PointLedgerRepository;
import java.util.List;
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
public class PointChargeApiTest {

    private static final String ADMIN_EMAIL = "admin@dailymall.com";
    private static final String ADMIN_PASSWORD = "Admin123!";
    private static final String PASSWORD = "Test123!";

    @Autowired
    MockMvc mockMvc;

    @Autowired
    PointChargeRepository chargeRepository;

    @Autowired
    PointLedgerRepository ledgerRepository;

    private Long userId;
    private String userToken;
    private String adminToken;

    @BeforeEach
    void setUp() throws Exception {

        String email = "chg-" + UUID.randomUUID().toString().substring(0, 8) + "@dailymall.com";
        String signupBody = mockMvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON).content("""
                {"email":"%s","password":"%s","passwordConfirm":"%s","name":"테스트","phone":"010-1234-5678"}
                """.formatted(email, PASSWORD, PASSWORD)))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        userId = ((Number) JsonPath.read(signupBody, "$.data.userId")).longValue();

        userToken = login(email, PASSWORD);
        adminToken = login(ADMIN_EMAIL, ADMIN_PASSWORD);
    }

    @Test
    @DisplayName("충전 신청만 하면 잔액에 반영되지 않는다.")
    void notReflectedBeforeApproval() throws Exception {
        requestCharge(50000)
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.status").value("REQUESTED"))
            .andExpect(jsonPath("$.data.depositorName").value("홍길동"));

        myPoint()
            .andExpect(jsonPath("$.data.balance").value(0))
            .andExpect(jsonPath("$.data.recentLedgers.length()").value(0));
    }

    @Test
    @DisplayName("관리자가 승인하면 잔액과 원장에 반영되고, 신청 건에 관리지자와 원장 행이 남는다.")
    void reflectedAfterApproval() throws Exception {
        Long chargeId = requestChargeAndGetId(50000);

        approve(adminToken, chargeId)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("APPROVED"))
            .andExpect(jsonPath("$.data.approvedBy").isNotEmpty())
            .andExpect(jsonPath("$.data.approvedAt").isNotEmpty());

        myPoint()
            .andExpect(jsonPath("$.data.balance").value(50000))
            .andExpect(jsonPath("$.data.recentLedgers[0].type").value("CHARGE"))
            .andExpect(jsonPath("$.data.recentLedgers[0].amount").value(50000));

        PointCharge charge = chargeRepository.findById(chargeId).orElseThrow();
        List<PointLedger> ledgers = ledgerRepository.findTop20ByUserIdOrderByIdDesc(userId);
        assertThat(charge.getLedgerId()).isEqualTo(ledgers.get(0).getId());
    }

    @Test
    @DisplayName("이미 승인된 신청을 다시 승인하면 409, 포인트는 한 번만 들어간다.")
    void approveTwice() throws Exception {

        Long chargeId = requestChargeAndGetId(50000);

        approve(adminToken, chargeId).andExpect(status().isOk());

        approve(adminToken, chargeId)
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.error.errorCode").value("ALREADY_PROCESSED_CHARGE"));

        myPoint().andExpect(jsonPath("$.data.balance").value(50000));
    }

    @Test
    @DisplayName("일반 회원은 승인할 수 없다 → 403")
    void userCannotApprove() throws Exception {
        Long chargeId = requestChargeAndGetId(50000);

        approve(userToken, chargeId)
            .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("없는 신청 승인 → 404 NOT_FOUND_POINT_CHARGE")
    void approveNotFound() throws Exception {
        approve(adminToken, 999_999L)
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.error.errorCode").value("NOT_FOUND_POINT_CHARGE"));
    }

    @Test
    @DisplayName("1,000원 미만 신청 → 400 VALIDATION_ERROR")
    void tooSmallAmount() throws Exception {
        requestCharge(500)
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.errorCode").value("VALIDATION_ERROR"));
    }

    private ResultActions requestCharge(int amount) throws Exception {
        return mockMvc.perform(post("/api/points/charges")
            .header("Authorization", "Bearer " + userToken)
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {"amount": %d, "depositorName": "홍길동"}
                """.formatted(amount)));
    }

    private Long requestChargeAndGetId(int amount) throws Exception {
        String body = requestCharge(amount)
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.data.chargeId")).longValue();
    }

    private ResultActions approve(String token, Long chargeId) throws Exception {
        return mockMvc.perform(patch("/api/admin/points/charges/{chargeId}/approve", chargeId)
            .header("Authorization", "Bearer " + token));
    }

    private ResultActions myPoint() throws Exception {
        return mockMvc.perform(get("/api/points/me").header("Authorization", "Bearer " + userToken));
    }

    private String login(String email, String password) throws Exception {
        String body = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                {"email":"%s","password":"%s"}
                """.formatted(email, password)))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.data.accessToken");
    }
}
