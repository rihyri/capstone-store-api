package com.sparta.store_api.domain.coupon;

import static org.assertj.core.api.Assertions.assertThat;

import com.sparta.store_api.domain.coupon.entity.Coupon;
import com.sparta.store_api.domain.coupon.entity.CouponTargetType;
import com.sparta.store_api.domain.coupon.entity.CouponType;
import com.sparta.store_api.domain.coupon.entity.ExpirationType;
import com.sparta.store_api.domain.coupon.repository.CouponRepository;
import com.sparta.store_api.domain.coupon.service.UserCouponService;
import com.sparta.store_api.global.exception.BusinessException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.IntToLongFunction;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

// @Transaction을 붙이지 않는다.
@SpringBootTest
class CouponIssueConcurrencyTest {

    private static final int REQUESTS = 10;

    @Autowired
    UserCouponService userCouponService;

    @Autowired
    CouponRepository couponRepository;

    @Autowired
    JdbcTemplate jdbcTemplate;

    private Long couponId;

    @AfterEach
    void cleanUp() {
        jdbcTemplate.update("DELETE FROM user_coupon WHERE coupon_id = ?", couponId);
        jdbcTemplate.update("DELETE FROM coupon WHERE id = ?", couponId);
    }

    @Test
    @DisplayName("수량 3장에 회원 10명이 동시에 요청 → 정확히 3장만 발급")
    void neverExceedsTotalQuantity() throws Exception {

        couponId = saveCoupon(3);

        assertThat(issueTogether(i -> i + 1)).isEqualTo(3);
        assertIssued(3);
    }

    @Test
    @DisplayName("같은 회원이 동시에 10번 요청 → 1장만 발급")
    void onePerUser() throws Exception {

        couponId = saveCoupon(null);

        assertThat(issueTogether(i -> 1L)).isEqualTo(1);
        assertIssued(1);
    }

    private Long saveCoupon(Integer totalQuantity) {
        return couponRepository.save(Coupon.builder()
            .name("동시성 테스트 쿠폰")
            .type(CouponType.FIXED_AMOUNT)
            .discountValue(3000)
            .minOrderAmount(0)
            .expirationType(ExpirationType.DAYS_FROM_ISSUE)
            .validDays(7)
            .targetType(CouponTargetType.ALL)
            .totalQuantity(totalQuantity)
            .build()).getId();
    }

    // 요청 10개를 동시에 시작하고 성공한 개수를 센다.
    private int issueTogether(IntToLongFunction userIdOf) throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        try (ExecutorService executor = Executors.newFixedThreadPool(REQUESTS)) {
            List<Future<Boolean>> futures = new ArrayList<>();
            for (int i = 0; i < REQUESTS; i++) {
                long userId = userIdOf.applyAsLong(i);
                futures.add(executor.submit(() -> {
                    start.await();
                    return tryIssue(userId);
                }));
            }
            start.countDown();

            int success = 0;
            for (Future<Boolean> future : futures) {
                if (future.get(20, TimeUnit.SECONDS)) {
                    success++;
                }
            }

            return success;
        }
    }

    private boolean tryIssue(long userId) {
        try {
            userCouponService.issue(userId, couponId);
            return true;
        } catch (BusinessException e) {
            return false;
        }
    }

    private void assertIssued(int expected) {
        Integer rows = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM user_coupon WHERE coupon_id = ?", Integer.class, couponId);
        assertThat(rows).isEqualTo(expected);
        assertThat(couponRepository.findById(couponId).orElseThrow().getIssuedQuantity()).isEqualTo(expected);
    }
}
