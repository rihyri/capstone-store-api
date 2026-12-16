package com.sparta.store_api.domain.user.repository;

import java.time.Duration;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class LoginAttemptRepository {

    private static final String FAIL_KEY = "login:fail:";
    private static final String LOCK_KEY = "login:lock:";

    private final StringRedisTemplate redisTemplate;

    // 실패 횟수 + 1 후 현재 횟수 반환
    public long increaseFailCount(String email, Duration window) {
        String key = FAIL_KEY + normalize(email);

        Long count = redisTemplate.opsForValue().increment(key);

        if (count != null && count == 1) {
            redisTemplate.expire(key, window);
        }
        return count == null ? 0 : count;
    }

    public void resetFailCount(String email) {
        redisTemplate.delete(FAIL_KEY + normalize(email));
    }

    public void lock(String email, Duration duration) {
        redisTemplate.opsForValue().set(LOCK_KEY + normalize(email), "locked", duration);
        resetFailCount(email);
    }

    // 잠겨 있으면 남은 시각, 아니면 empty 반환
    public Optional<Duration> getLockRemaining(String email) {
        Long seconds = redisTemplate.getExpire(LOCK_KEY + normalize(email), TimeUnit.SECONDS);

        // 키가 없으면 -2, TTL이 없으면 -1
        return (seconds != null && seconds > 0) ? Optional.of(Duration.ofSeconds(seconds)) : Optional.empty();
    }

    private String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
