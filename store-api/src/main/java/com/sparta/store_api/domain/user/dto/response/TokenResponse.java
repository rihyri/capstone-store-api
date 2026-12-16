package com.sparta.store_api.domain.user.dto.response;

public record TokenResponse (
    String accessToken,
    String refreshToken,
    long accessTokenExpiresIn
) {
}
