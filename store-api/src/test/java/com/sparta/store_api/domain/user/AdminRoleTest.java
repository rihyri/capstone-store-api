package com.sparta.store_api.domain.user;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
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
public class AdminRoleTest {

    @Autowired
    MockMvc mockMvc;

    private static final String ADMIN_EMAIL = "admin@dailymall.com";
    private static final String ADMIN_PASSWORD = "Admin123!";
    private static final String PASSWORD = "Test123!";

    private String userEmail;
    private Long userId;

    @BeforeEach
    void signup() throws Exception {
        userEmail = "role-" + UUID.randomUUID().toString().substring(0, 8) + "@dailymall.com";
        String body = mockMvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON).content("""
                        {"email":"%s","password":"%s","passwordConfirm":"%s","name":"테스트","phone":"010-1234-5678"}
                        """.formatted(userEmail, PASSWORD, PASSWORD)))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        userId = ((Number) JsonPath.read(body, "$.data.userId")).longValue();
    }

    @Test
    @DisplayName("일반 회원이 관리자 API 호출 → 403 FORBIDDEN")
    void userCallsAdminApi() throws Exception {
        String userToken = accessToken(userEmail, PASSWORD);

        changeRole(userToken, userId, "ADMIN")
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.error.errorCode").value("FORBIDDEN"));
    }

    @Test
    @DisplayName("토큰 없이 관리자 API 호출 → 401")
    void noToken() throws Exception {
        mockMvc.perform(patch("/api/admin/users/{userId}/role", userId)
                .contentType(MediaType.APPLICATION_JSON).content("{\"role\":\"ADMIN\"}"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("관리자는 회원을 ADMIN으로 변경할 수 있다.")
    void adminPromoteUser() throws Exception {
        String adminToken = accessToken(ADMIN_EMAIL, ADMIN_PASSWORD);

        changeRole(adminToken, userId, "ADMIN")
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.role").value("ADMIN"));
    }

    @Test
    @DisplayName("권한 변경 후 다시 로그인하면 새 권한의 토큰이 발급된다.")
    void newRoleAfterRelogin() throws Exception {
        String adminToken = accessToken(ADMIN_EMAIL, ADMIN_PASSWORD);

        changeRole(adminToken, userId, "ADMIN")
            .andExpect(status().isOk());

        String promotedToken = accessToken(userEmail, PASSWORD);

        // 승격된 회원이 관리자 API 사용 가능 (ID는 일부러 틀린 회원 → 응답이 404면 성공한 것)
        changeRole(promotedToken, 999_999L, "USER")
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.error.errorCode").value("NOT_FOUND_USER"));
    }

    @Test
    @DisplayName("관리자가 자기 권한을 바꾸려면 400 CANNOT_CHANGE_OWN_ROLE")
    void cannotChangeOwnRole() throws Exception {
        String adminToken = accessToken(ADMIN_EMAIL, ADMIN_PASSWORD);
        Long adminId = userIdOf(adminToken);

        changeRole(adminToken, adminId, "USER")
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.errorCode").value("CANNOT_CHANGE_OWN_ROLE"));
    }

    @Test
    @DisplayName("enum에 없는 role 값 → 400 VALIDATION_ERROR")
    void invalidRole() throws Exception {
        String adminToken = accessToken(ADMIN_EMAIL, ADMIN_PASSWORD);

        changeRole(adminToken, userId, "SUPER")
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.errorCode").value("VALIDATION_ERROR"));
    }

    private org.springframework.test.web.servlet.ResultActions changeRole(String token, Long targetId, String role) throws Exception {
        return mockMvc.perform(patch("/api/admin/users/{userId}/role", targetId)
            .header("Authorization", "Bearer " + token)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"role\":\"%s\"}".formatted(role)));
    }

    private String accessToken(String email, String password) throws Exception {
        String body = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                {"email":"%s","password":"%s"}
                """.formatted(email, password)))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.data.accessToken");
    }

    @Autowired
    com.sparta.store_api.global.security.JwtProvider jwtProvider;

    private Long userIdOf(String accessToken) {
        return jwtProvider.getUserId(jwtProvider.parseAccessToken(accessToken));
    }
}
