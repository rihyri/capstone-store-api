package com.sparta.store_api.domain.user.dto.response;

import com.sparta.store_api.domain.user.entity.Role;
import com.sparta.store_api.domain.user.entity.User;
import java.time.LocalDateTime;

public record SignupResponse(Long userId, String email, String name, Role role, LocalDateTime createdAt) {

    public static SignupResponse from(User user) {
        return new SignupResponse(user.getId(), user.getEmail(), user.getName(), user.getRole(), user.getCreatedAt());
    }
}
