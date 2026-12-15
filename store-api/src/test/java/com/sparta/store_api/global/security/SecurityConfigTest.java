package com.sparta.store_api.global.security;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sparta.store_api.global.exception.BusinessException;
import com.sparta.store_api.global.exception.ErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;

@WebMvcTest(controllers = SecurityConfigTest.TestController.class)
@Import({SecurityConfigTest.TestController.class, SecurityConfig.class})
class SecurityConfigTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    JwtProvider jwtProvider;

    @Test
    @DisplayName("토큰 없이 보호 API → 401 UNAUTHORIZED")
    void noToken() throws Exception {
        mockMvc.perform(get("/api/test/protected"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.error.errorCode").value("UNAUTHORIZED"));
    }

    @Test
    @DisplayName("만료된 Access Token → EXPIRED_TOKEN")
    void expiredToken() throws Exception {

        given(jwtProvider.parseAccessToken("expired-token"))
            .willThrow(new BusinessException(ErrorCode.EXPIRED_TOKEN));

        mockMvc.perform(get("/api/test/protected").header("Authorization", "Bearer expired-token"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.error.errorCode").value("EXPIRED_TOKEN"));
    }

    @Test
    @DisplayName("만료된 토큰이 붙어 있어도 permitAll API는 통과")
    void expiredTokenOnPublicApi() throws Exception {

        given(jwtProvider.parseAccessToken("expired-token"))
            .willThrow(new BusinessException(ErrorCode.EXPIRED_TOKEN));

        mockMvc.perform(get("/api/users/check-email").header("Authorization", "Bearer expired-token"))
            .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(roles = "USER")
    @DisplayName("일반 회원이 관리자 API → 403 FORBIDDEN")
    void userOnAdminApi() throws Exception {
        mockMvc.perform(get("/api/admin/test"))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.error.errorCode").value("FORBIDDEN"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("관리자는 관리자 API 접근 가능")
    void adminOnAdminApi() throws Exception {
        mockMvc.perform(get("/api/admin/test"))
            .andExpect(status().isOk());
    }

    @RestController
    static class TestController {

        @GetMapping("/api/test/protected")
        String protectedApi() {
            return "ok";
        }

        @GetMapping("/api/admin/test")
        String adminApi() {
            return "ok";
        }
    }
}