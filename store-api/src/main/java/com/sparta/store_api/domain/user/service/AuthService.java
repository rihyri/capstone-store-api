package com.sparta.store_api.domain.user.service;

import com.sparta.store_api.domain.user.dto.request.LoginRequest;
import com.sparta.store_api.domain.user.dto.request.ReissueRequest;
import com.sparta.store_api.domain.user.dto.response.TokenResponse;
import com.sparta.store_api.domain.user.entity.User;
import com.sparta.store_api.domain.user.repository.LoginAttemptRepository;
import com.sparta.store_api.domain.user.repository.RefreshTokenRepository;
import com.sparta.store_api.domain.user.repository.UserRepository;
import com.sparta.store_api.global.exception.BusinessException;
import com.sparta.store_api.global.exception.ErrorCode;
import com.sparta.store_api.global.security.JwtProvider;
import java.time.Duration;
import java.util.Optional;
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

    private static final int MAX_FAIL_COUNT = 5;
    private static final Duration LOCK_DURATION = Duration.ofMinutes(10);
    private static final Duration FAIL_COUNT_WINDOW = Duration.ofMinutes(10);

    private final LoginAttemptRepository loginAttemptRepository;

    public TokenResponse login(LoginRequest request) {

       String email = request.email();

       // 1. 가장 먼저 잠금 확인 (비밀번호가 맞아도 잠겨 있으면 거부
       checkNotLocked(email);

       // 2. 이메일, 탈퇴 여부, 비밀번호 확인
        Optional<User> user = userRepository.findByEmail(email)
            .filter(User::isActive)
            .filter(u -> passwordEncoder.matches(request.password(), u.getPassword()));

        if (user.isEmpty()) {
            throw handleLoginFailure(email);    // 3. 실패 → 횟수 증가, 5회면 잠금
        }

        // 4. 성공 → 연속 실패 횟수 초기화
        loginAttemptRepository.resetFailCount(email);
        return issueTokens(user.get());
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

    private void checkNotLocked(String email) {
        loginAttemptRepository.getLockRemaining(email)
            .ifPresent(remaining -> {
                throw lockedException(remaining);
            });
    }

    private BusinessException handleLoginFailure(String email) {
        long failCount = loginAttemptRepository.increaseFailCount(email, FAIL_COUNT_WINDOW);

        if (failCount >= MAX_FAIL_COUNT) {
            loginAttemptRepository.lock(email, LOCK_DURATION);
            return lockedException(LOCK_DURATION);
        }

        return new BusinessException(ErrorCode.LOGIN_FAILED);
    }

    private BusinessException lockedException(Duration remaining) {
        String message = "로그인 %d회 실패로 계정이 잠겼습니다. %d분 %d초 후 다시 시도해 주세요."
            .formatted(MAX_FAIL_COUNT, remaining.toMinutes(), remaining.toSecondsPart());
        return new BusinessException(ErrorCode.ACCOUNT_LOCKED, message);
    }
}
