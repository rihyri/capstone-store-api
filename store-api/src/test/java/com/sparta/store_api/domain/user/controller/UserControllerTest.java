package com.sparta.store_api.domain.user.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.junit.jupiter.api.Assertions.*;

import com.sparta.store_api.domain.user.dto.SignupResponse;
import com.sparta.store_api.domain.user.entity.Role;
import com.sparta.store_api.domain.user.service.UserService;
import com.sparta.store_api.global.exception.BusinessException;
import com.sparta.store_api.global.exception.ErrorCode;
import com.sparta.store_api.global.security.JwtProvider;
import java.time.LocalDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(UserController.class)
class UserControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    UserService userService;

    @MockitoBean
    JwtProvider jwtProvider;

    private static final String VALID_BODY = """
        {"email":"test@dailymall.com","password":"Passw0rd!","passwordConfirm":"Passw0rd!","name":"김르탄","phone":"010-1234-5678"}
        """;

    @Test
    @DisplayName("가입 성공 시 201")
    void signup_201() throws Exception {

        given(userService.signup(any())).willReturn(new SignupResponse(1L, "test@dailymall.com", "김르탄", Role.USER, LocalDateTime.now()));

        mockMvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.userId").value(1))
            .andExpect(jsonPath("$.data.role").value("USER"));
    }

    @Test
    @DisplayName("[수용 기준] 중복 이메일이면 409")
    void signup_409() throws Exception {

        given(userService.signup(any())).willThrow(new BusinessException(ErrorCode.DUPLICATE_EMAIL));

        mockMvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.error.errorCode").value("DUPLICATE_EMAIL"));
    }

    @Test
    @DisplayName("[수용 기준] 비밀번호에 특수문자가 없으면 400")
    void signup_400_password() throws Exception {

        String body = """
                {"email":"test@dailymall.com","password":"Password1","name":"김르탄","phone":"010-1234-5678"}
                """;

        mockMvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.errorCode").value("VALIDATION_ERROR"));
    }

    @Test
    @DisplayName("[수용 기준] 비밀번호 8자 미만이면 400")
    void signup_400_short() throws Exception {

        String body = """
                {"email":"test@dailymall.com","password":"Pw0rd!","name":"김르탄","phone":"010-1234-5678"}
                """;

        mockMvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("비밀번호와 비밀번호 확인이 다르면 400")
    void signup_400_password_mismatch() throws Exception {

        String body = """
            {"email":"test@dailymall.com","password":"Passw0rd!","passwordConfirm":"Passw0rd?","name":"김르탄","phone":"010-1234-5678"}
            """;

        mockMvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.errorCode").value("VALIDATION_ERROR"))
            .andExpect(jsonPath("$.error.errorMessage").value(
                org.hamcrest.Matchers.containsString("일치하지 않습니다")));
    }
}