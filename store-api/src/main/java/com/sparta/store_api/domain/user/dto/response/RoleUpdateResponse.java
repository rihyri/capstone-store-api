package com.sparta.store_api.domain.user.dto.response;

import com.sparta.store_api.domain.user.entity.Role;
import com.sparta.store_api.domain.user.entity.User;

public record RoleUpdateResponse(
    Long userId, String email, Role role
) {

    public static RoleUpdateResponse from(User user) {
        return new RoleUpdateResponse(user.getId(), user.getEmail(), user.getRole());
    }
}
