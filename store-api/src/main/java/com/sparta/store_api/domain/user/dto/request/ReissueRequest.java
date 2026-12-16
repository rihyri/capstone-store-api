package com.sparta.store_api.domain.user.dto.request;

import jakarta.validation.constraints.NotBlank;

public record ReissueRequest (@NotBlank String refreshToken) {

    @Override
    public String toString() {
        return "ReissueRequest[***]";
    }
}
