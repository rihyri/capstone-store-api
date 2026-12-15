package com.sparta.store_api.global.exception;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sparta.store_api.global.response.ApiResponse;
import com.sparta.store_api.global.security.JwtProvider;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@WebMvcTest(controllers = GlobalExceptionHandlerTest.TestController.class)
@Import(GlobalExceptionHandlerTest.TestController.class)
public class GlobalExceptionHandlerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    JwtProvider jwtProvider;

    @Test
    @DisplayName("성공 응답은 data 만 있고 error 는 없다.")
    void success() throws Exception {
        mockMvc.perform(get("/test/ok"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.message").value("ok"))
            .andExpect(jsonPath("$.error").doesNotExist());
    }

    @Test
    @DisplayName("BusinessException 은 ErrorCode 의 상태 코드로 응답한다")
    void business() throws Exception {
        mockMvc.perform(get("/test/business"))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.error.errorCode").value("DUPLICATE_EMAIL"))
            .andExpect(jsonPath("$.data").doesNotExist());
    }

    @Test
    @DisplayName("@Valid 실패는 400 VALIDATION_ERROR")
    void validation() throws Exception {
        mockMvc.perform(post("/test/valid").contentType(MediaType.APPLICATION_JSON).content("{\"name\": \"\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.errorCode").value("VALIDATION_ERROR"));
    }

    @Test
    @DisplayName("깨진 JSON 도 400 VALIDATION_ERROR")
    void brokenJson() throws Exception {
        mockMvc.perform(post("/test/valid").contentType(MediaType.APPLICATION_JSON).content("{name"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.errorCode").value("VALIDATION_ERROR"));
    }

    @Test
    @DisplayName("예상 못 한 예외는 500, 내부 메시지는 숨긴다.")
    void unexpected() throws Exception {
        mockMvc.perform(get("/test/unexpected"))
            .andExpect(status().isInternalServerError())
            .andExpect(jsonPath("$.error.errorCode").value("INTERNAL_SERVER_ERROR"))
            .andExpect(jsonPath("$.error.errorMessage").value("서버 내부 오류가 발생했습니다."));
    }

    @RestController
    static class TestController {

        @GetMapping("/test/ok")
        ApiResponse<Map<String, String>> ok() {
            return ApiResponse.success(Map.of("message", "ok"));
        }

        @GetMapping("/test/business")
        ApiResponse<Void> business() {
            throw new BusinessException(ErrorCode.DUPLICATE_EMAIL);
        }

        @PostMapping("/test/valid")
        ApiResponse<String> valid(@Valid @RequestBody TestRequest request) {
            return ApiResponse.success(request.name());
        }

        @GetMapping("/test/unexpected")
        ApiResponse<Void> unexpected() {
            throw new IllegalStateException("내부 정보가 담긴 메시지");
        }
    }

    record TestRequest(@NotBlank String name) {
    }
}
