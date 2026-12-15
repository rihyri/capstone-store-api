package com.sparta.store_api.global.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sparta.store_api.global.exception.BusinessException;
import com.sparta.store_api.global.exception.ErrorCode;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import java.time.Duration;
import java.util.Base64;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class JwtProviderTest {

    private static String randomSecret() {
        return Base64.getEncoder().encodeToString(Jwts.SIG.HS256.key().build().getEncoded());
    }

    private final JwtProvider jwtProvider = new JwtProvider(
        new JwtProperties(randomSecret(), Duration.ofMinutes(30), Duration.ofDays(14)));

    @Test
    @DisplayName("Access Token 발급 후 파싱하면 userId와 role을 얻는다.")
    void createAndParse() {
        String token = jwtProvider.createAccessToken(1L, "USER");

        Claims claims = jwtProvider.parseAccessToken(token);

        assertThat(jwtProvider.getUserId(claims)).isEqualTo(1L);
        assertThat(jwtProvider.getRole(claims)).isEqualTo("USER");
    }

    @Test
    @DisplayName("다른 키로 서명된 토큰 → INVALID TOKEN")
    void otherKey() {
        JwtProvider otherProvider = new JwtProvider(
            new JwtProperties(randomSecret(), Duration.ofMinutes(30), Duration.ofDays(14)));

        String token = otherProvider.createAccessToken(1L, "ADMIN");

        assertThatThrownBy(() -> jwtProvider.parseAccessToken(token))
            .isInstanceOf(BusinessException.class)
            .extracting("errorCode").isEqualTo(ErrorCode.INVALID_TOKEN);
    }

    @Test
    @DisplayName("형식이 깨진 문자열 → INVALID_TOKEN")
    void malformed() {
        assertThatThrownBy(() -> jwtProvider.parseAccessToken("not-a-jwt"))
            .isInstanceOf(BusinessException.class)
            .extracting("errorCode").isEqualTo(ErrorCode.INVALID_TOKEN);
    }

    @Test
    @DisplayName("Refresh Token을 Access 자리에 쓰면 INVALID_TOKEN")
    void refreshAsAccess() {
        String refresh = jwtProvider.createRefreshToken(1L);

        assertThatThrownBy(() -> jwtProvider.parseAccessToken(refresh))
            .isInstanceOf(BusinessException.class)
            .extracting("errorCode").isEqualTo(ErrorCode.INVALID_TOKEN);
    }
}