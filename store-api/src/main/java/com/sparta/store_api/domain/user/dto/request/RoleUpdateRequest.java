package com.sparta.store_api.domain.user.dto.request;

import com.sparta.store_api.domain.user.entity.Role;
import jakarta.validation.constraints.NotNull;

public record RoleUpdateRequest(
    @NotNull(message = "role은 필수입니다.")Role role
) {
}
