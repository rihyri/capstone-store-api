package com.sparta.store_api.domain.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public class LoginLockTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    StringRedisTemplate redisTemplate;

    private static final String PASSWORD = "Test123!";
    private static final String WRONG = "Wrong123!";
    private String email;

    @BeforeEach
    void signup() throws Exception {
        email = "lock-" + UUID.randomUUID().toString().substring(0, 8) + "@gmail.com";
        mockMvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON).content("""
                        {"email":"%s","password":"%s","passwordConfirm":"%s","name":"김르탄","phone":"010-1234-5678"}
                        """.formatted(email, PASSWORD, PASSWORD)))
            .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("4회 실패는 401 LOGIN_FAILED, 5회째에 423 ACCOUNT_LOCKED + 남은 시간 안내")
    void lockAtFifth() throws Exception {

        for (int i = 0; i < 4; i ++) {
            login(email, WRONG).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.errorCode").value("LOGIN_FAILED"));
        }

        login(email, WRONG)
            .andExpect(status().isLocked())
            .andExpect(jsonPath("$.error.errorCode").value("ACCOUNT_LOCKED"))
            .andExpect(jsonPath("$.error.errorMessage").value(containsString("분")));
    }

    @Test
    @DisplayName("잠금 중에는 비밀번호가 맞아도 423, 잠금 TTL은 약 10분")
    void lockedEventWithCorrectPassword() throws Exception {

        failFiveTimes(email);

        login(email, PASSWORD).andExpect(status().isLocked());

        Long ttl = redisTemplate.getExpire("login:lock:" + email.toLowerCase(), TimeUnit.SECONDS);
        assertThat(ttl).isBetween(590L, 600L);
    }

    @Test
    @DisplayName("잠금이 풀리면(키 만료) 다시 로그인 가능")
    void unlockAfterExpire() throws Exception {

        failFiveTimes(email);

        redisTemplate.delete("login:lock:" + email.toLowerCase());

        login(email, PASSWORD).andExpect(status().isOk());
    }

    @Test
    @DisplayName("연속 실패가 아니면 잠기지 않는다 (4회 실패 → 성공 → 4회 실패)")
    void resetOnSuccess() throws Exception {

        for (int i = 0; i < 4; i ++) {
            login(email, WRONG);
        }

        login(email, PASSWORD).andExpect(status().isOk());

        for (int i = 0; i < 4; i ++) {
            login(email, WRONG).andExpect(status().isUnauthorized());
        }
    }

    @Test
    @DisplayName("이메일 대소문자를 바꿔도 같은 잠금이 적용된다.")
    void caseInsensitive() throws Exception {

        failFiveTimes(email.toUpperCase());

        login(email, PASSWORD).andExpect(status().isLocked());
    }

    private void failFiveTimes(String targetEmail) throws Exception {

        for (int i = 0; i < 5; i ++) {
            login(targetEmail, WRONG);
        }
    }

    private ResultActions login(String targetEmail, String password) throws Exception {
        return mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                {"email":"%s","password":"%s"}
                """.formatted(targetEmail, password)));
    }
}
