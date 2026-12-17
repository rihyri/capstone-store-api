package com.sparta.store_api.domain.user.controller;

import com.sparta.store_api.domain.user.dto.request.RoleUpdateRequest;
import com.sparta.store_api.domain.user.dto.response.RoleUpdateResponse;
import com.sparta.store_api.domain.user.service.UserService;
import com.sparta.store_api.global.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "관리자 - 회원", description = "[USR-03] 관리자 권한 분리")
@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
public class AdminUserController {

    private final UserService userService;

    @Operation(summary = "회원 권한 변경")
    @PatchMapping("/{userId}/role")
    public ApiResponse<RoleUpdateResponse> changeRole(
        @AuthenticationPrincipal long adminId,
        @PathVariable Long userId,
        @Valid @RequestBody RoleUpdateRequest request
    ) {
        return ApiResponse.success(userService.changeRole(adminId, userId, request.role()));
    }
}
