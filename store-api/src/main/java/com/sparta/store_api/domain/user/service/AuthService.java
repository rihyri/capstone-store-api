package com.sparta.store_api.domain.user.service;

import com.sparta.store_api.domain.user.dto.request.LoginRequest;
import com.sparta.store_api.domain.user.dto.request.ReissueRequest;
import com.sparta.store_api.domain.user.dto.response.TokenResponse;
import com.sparta.store_api.domain.user.entity.User;
import com.sparta.store_api.domain.user.repository.RefreshTokenRepository;
import com.sparta.store_api.domain.user.repository.UserRepository;
import com.sparta.store_api.global.exception.BusinessException;
import com.sparta.store_api.global.exception.ErrorCode;
import com.sparta.store_api.global.security.JwtProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtProvider jwtProvider;
    private final RefreshTokenRepository refreshTokenRepository;

    public TokenResponse login(LoginRequest request) {

        User user = userRepository.findByEmail(request.email())
            .filter(User::isActive)
            .filter(u -> passwordEncoder.matches(request.password(), u.getPassword()))
            .orElseThrow(() -> new BusinessException(ErrorCode.LOGIN_FAILED));

        return issueTokens(user);
    }

    public TokenResponse reissue(ReissueRequest request) {

        Long userId = parseUserId(request.refreshToken());

        String saved = refreshTokenRepository.getAndDelete(userId)
            .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN));

        // 서명은 맞는데 저장된 토큰과 다를 경우
        if (!saved.equals(request.refreshToken())) {
            throw new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN);
        }

        User user = userRepository.findById(userId)
            .filter(User::isActive)
            .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN));

        return issueTokens(user);
    }

    private TokenResponse issueTokens(User user) {

        String accessToken = jwtProvider.createAccessToken(user.getId(), user.getRole().name());
        String refreshToken = jwtProvider.createRefreshToken(user.getId());

        refreshTokenRepository.save(user.getId(), refreshToken, jwtProvider.getRefreshTokenValidity());

        return new TokenResponse(accessToken, refreshToken, jwtProvider.getAccessTokenValidity().toSeconds());
    }

    private Long parseUserId(String refreshToken) {
        try {
            return jwtProvider.getUserId(jwtProvider.parseRefreshToken(refreshToken));
        } catch (BusinessException e) {
            throw new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN);
        }
    }
}
