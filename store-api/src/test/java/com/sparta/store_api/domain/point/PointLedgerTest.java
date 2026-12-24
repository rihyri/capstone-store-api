package com.sparta.store_api.domain.point;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.sparta.store_api.domain.point.entity.LedgerType;
import com.sparta.store_api.domain.point.entity.PointLedger;
import com.sparta.store_api.domain.point.repository.PointBalanceRepository;
import com.sparta.store_api.domain.point.repository.PointLedgerRepository;
import com.sparta.store_api.domain.point.service.PointService;
import jakarta.persistence.EntityManager;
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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public class PointLedgerTest {

    private static final String PASSWORD = "Test123!";

    @Autowired
    MockMvc mockMvc;

    @Autowired
    PointService pointService;

    @Autowired
    PointBalanceRepository balanceRepository;

    @Autowired
    PointLedgerRepository ledgerRepository;

    @Autowired
    JdbcTemplate jdbcTemplate;

    @Autowired
    EntityManager em;

    private Long userId;
    private String token;

    @BeforeEach
    void setUp() throws Exception {
        String email = "pnt-" + UUID.randomUUID().toString().substring(0, 8) + "@dailymall.com";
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
    @DisplayName("충전할 때마다 잔액이 늘고, 원장에 금액과 변경 후 잔액이 기록된다.")
    void chargeRecordsLedger() {

        pointService.charge(userId, 10000);
        pointService.charge(userId, 5000);

        em.flush();
        em.clear();

        assertThat(balanceRepository.findById(userId).orElseThrow().getBalance()).isEqualTo(15000);

        List<PointLedger> ledgers = ledgerRepository.findTop20ByUserIdOrderByIdDesc(userId);
        assertThat(ledgers)
            .extracting(PointLedger::getType, PointLedger::getAmount, PointLedger::getBalanceAfter, PointLedger::getRemainingAmount)
            .containsExactly(
                tuple(LedgerType.CHARGE, 5000, 15000, 5000),
                tuple(LedgerType.CHARGE, 10000, 10000, 10000));
        assertThat(ledgers).allMatch(l -> l.getExpiresAt() == null);
    }

    @Test
    @DisplayName("잔액 = 원장 합계")
    void balanceEqualsLedgerSum() {

        pointService.charge(userId, 50000);
        pointService.charge(userId, 3000);
        pointService.charge(userId, 700);

        em.flush();

        int balance = balanceRepository.findById(userId).orElseThrow().getBalance();
        assertThat(ledgerRepository.sumAmountByUserId(userId)).isEqualTo(balance);

        List<Map<String, Object>> mismatches = jdbcTemplate.queryForList("""
            SELECT b.user_id
            FROM point_balance b
            LEFT JOIN point_ledger l ON l.user_id = b.user_id
            WHERE b.user_id = ?
            GROUP BY b.user_id, b.balance
            HAVING b.balance <> COALESCE(SUM(l.amount), 0)
            """, userId);

        assertThat(mismatches).isEmpty();
    }

    @Test
    @DisplayName("0원 이하 충전은 거부한다.")
    void rejectNonPositive() {
        assertThatThrownBy(() -> pointService.charge(userId, 0))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("GET /api/points/me : 잔액과 최근 원장, 내부용 값은 숨김")
    void getMyPoint() throws Exception {

        pointService.charge(userId, 50000);

        mockMvc.perform(get("/api/points/me").header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.balance").value(50000))
            .andExpect(jsonPath("$.data.recentLedgers.length()").value(1))
            .andExpect(jsonPath("$.data.recentLedgers[0].type").value("CHARGE"))
            .andExpect(jsonPath("$.data.recentLedgers[0].amount").value(50000))
            .andExpect(jsonPath("$.data.recentLedgers[0].remainingAmount").doesNotExist());
    }

    @Test
    @DisplayName("포인트를 받은 적 없는 회원은 잔액 0, 원장 없음")
    void noPointYet() throws Exception {
        mockMvc.perform(get("/api/points/me").header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.balance").value(0))
            .andExpect(jsonPath("$.data.recentLedgers.length()").value(0));
    }

    @Test
    @DisplayName("토큰 없이 조회 → 401")
    void unauthorized() throws Exception {
        mockMvc.perform(get("/api/points/me"))
            .andExpect(status().isUnauthorized());
    }
}
