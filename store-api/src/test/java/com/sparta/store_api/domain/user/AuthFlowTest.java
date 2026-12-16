package com.sparta.store_api.domain.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public class AuthFlowTest {

    @Autowired
    MockMvc mockMvc;

    private static final String PASSWORD = "Test123!";
    private String email;

    @BeforeEach
    void signup() throws Exception {
        email = "user-" + UUID.randomUUID().toString().substring(0, 8) + "@gmail.com";
        mockMvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON).content("""
                {"email":"%s","password":"%s","passwordConfirm":"%s","name":"테스트","phone":"010-1234-5678"}
            """.formatted(email, PASSWORD, PASSWORD)))
            .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("로그인 성공 시 Access·Refresh Toekn과 만료 시간(초)을 받는다.")
    void login() throws Exception {
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(loginBody(PASSWORD)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
            .andExpect(jsonPath("$.data.refreshToken").isNotEmpty())
            .andExpect(jsonPath("$.data.accessTokenExpiresIn").value(1800));
    }

    @Test
    @DisplayName("비밀번호가 틀리면 401 LOGIN_FAILED")
    void loginFail() throws Exception {
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(loginBody("Wrong123!")))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.error.errorCode").value("LOGIN_FAILED"));
    }

    @Test
    @DisplayName("Refresh Token으로 재발급, 이전 Refresh Token은 재사용 불가")
    void reissueAndRotation() throws Exception {

        String oldRefresh = loginAndGetRefreshToken();

        // 1) 재발급 성공 → 새 Refresh Token은 이전 것과 다름
        String body = mockMvc.perform(post("/api/auth/reissue").contentType(MediaType.APPLICATION_JSON)
                    .content(reissueBody(oldRefresh)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
            .andReturn().getResponse().getContentAsString();
        String newRefresh = JsonPath.read(body, "$.data.refreshToken");
        assertThat(newRefresh).isNotEqualTo(oldRefresh);

        // 2) 이전 Refresh Token 재사용 → 401
        mockMvc.perform(post("/api/auth/reissue").contentType(MediaType.APPLICATION_JSON)
                    .content(reissueBody(oldRefresh)))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.error.errorCode").value("INVALID_REFRESH_TOKEN"));
    }

    @Test
    @DisplayName("Access Token을 재발급에 쓰면 401 INVALID_REFRESH_TOKEN")
    void reissueWithAccessToken() throws Exception {

        String body = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                    .content(loginBody(PASSWORD)))
            .andReturn().getResponse().getContentAsString();
        String accessToken = JsonPath.read(body, "$.data.accessToken");

        mockMvc.perform(post("/api/auth/reissue").contentType(MediaType.APPLICATION_JSON)
                .content(reissueBody(accessToken)))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.error.errorCode").value("INVALID_REFRESH_TOKEN"));
    }

    private String loginAndGetRefreshToken() throws Exception {
        String body = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody(PASSWORD)))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.data.refreshToken");
    }

    private String loginBody(String password) {
        return """
            {"email":"%s","password":"%s"}
            """.formatted(email, password);
    }

    private String reissueBody(String refreshToken) {
        return """
            {"refreshToken":"%s"}
            """.formatted(refreshToken);
    }
}
