package com.sparta.store_api.global.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.Base64;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class JwtPropertiesTest {

    @Autowired
    JwtProperties jwtProperties;

    @Test
    @DisplayName(".env의 JWT_SECRET이 읽히고, HS256에 충분한 길이(32바이트 이상)")
    void searchLoaded() {

        String secret = jwtProperties.secret();

        assertThat(secret).isNotBlank().doesNotStartWith("${");
        assertThat(Base64.getDecoder().decode(secret)).hasSizeGreaterThanOrEqualTo(32);
    }

    @Test
    @DisplayName("만료 시간 : Access 30분, Refresh 14일 (결정 로그)")
    void validity() {

        assertThat(jwtProperties.accessTokenValidity()).isEqualTo(Duration.ofMinutes(30));
        assertThat(jwtProperties.refreshTokenValidity()).isEqualTo(Duration.ofDays(14));
    }
}