package com.sparta.store_api.domain.user.controller;

import com.sparta.store_api.domain.user.dto.response.EmailCheckResponse;
import com.sparta.store_api.domain.user.dto.request.SignupRequest;
import com.sparta.store_api.domain.user.dto.response.SignupResponse;
import com.sparta.store_api.domain.user.service.UserService;
import com.sparta.store_api.global.response.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    // 이메일 중복 확인
    @GetMapping("/check-email")
    public ApiResponse<EmailCheckResponse> checkEmail(@RequestParam @NotBlank @Email String email) {
        return ApiResponse.success(new EmailCheckResponse(userService.isEmailAvailable(email)));
    }

    // 회원 가입
    @PostMapping
    public ResponseEntity<ApiResponse<SignupResponse>> signup(@Valid @RequestBody SignupRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.success(userService.signup(request)));
    }
}
