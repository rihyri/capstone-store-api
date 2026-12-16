package com.sparta.store_api.global.security;

import com.sparta.store_api.global.exception.BusinessException;
import com.sparta.store_api.global.exception.ErrorCode;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import java.time.Duration;
import java.util.Date;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

@Component
public class JwtProvider {

    private static final String ROLE_CLAIM = "role";
    private static final String TYPE_CLAIM = "type";
    private static final String ACCESS = "access";
    private static final String REFRESH = "refresh";

    private final JwtProperties properties;
    private final SecretKey key;

    public JwtProvider(JwtProperties properties) {
        this.properties = properties;
        this.key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(properties.secret()));
    }

    public String createAccessToken(Long userId, String role) {
        return Jwts.builder()
            .subject(String.valueOf(userId))
            .claim(ROLE_CLAIM, role)
            .claim(TYPE_CLAIM, ACCESS)
            .issuedAt(new Date())
            .expiration(expiresAt(properties.refreshTokenValidity()))
            .signWith(key)
            .compact();
    }

    public String createRefreshToken(Long userId) {
        return Jwts.builder()
            .subject(String.valueOf(userId))
            .claim(TYPE_CLAIM, REFRESH)
            .id(UUID.randomUUID().toString())
            .issuedAt(new Date())
            .expiration(expiresAt(properties.refreshTokenValidity()))
            .signWith(key)
            .compact();
    }

    public Claims parseAccessToken(String token) {
        return parse(token, ACCESS);
    }

    public Claims parseRefreshToken(String token) {
        return parse(token, REFRESH);
    }

    public Long getUserId(Claims claims) {
        return Long.valueOf(claims.getSubject());
    }

    public String getRole(Claims claims) {
        return claims.get(ROLE_CLAIM, String.class);
    }

    public Duration getRefreshTokenValidity() {
        return properties.refreshTokenValidity();
    }

    private Claims parse(String token, String expectedType) {
        Claims claims;

        try {
            claims = Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
        } catch (ExpiredJwtException e) {
            throw new BusinessException(ErrorCode.EXPIRED_TOKEN);
        } catch (JwtException | IllegalArgumentException e) {
            throw new BusinessException(ErrorCode.INVALID_TOKEN);
        }

        if (!expectedType.equals(claims.get(TYPE_CLAIM, String.class))) {
            throw new BusinessException(ErrorCode.INVALID_TOKEN);
        }

        return claims;
    }

    private Date expiresAt(Duration validity) {
        return new Date(System.currentTimeMillis() + validity.toMillis());
    }

    public Duration getAccessTokenValidity() {
        return properties.accessTokenValidity();
    }
}
