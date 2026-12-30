package com.sparta.store_api.domain.coupon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sparta.store_api.domain.coupon.entity.Coupon;
import com.sparta.store_api.domain.coupon.entity.CouponTargetType;
import com.sparta.store_api.domain.coupon.entity.CouponType;
import com.sparta.store_api.domain.coupon.entity.ExpirationType;
import com.sparta.store_api.domain.coupon.entity.UserCoupon;
import com.sparta.store_api.domain.coupon.entity.UserCouponStatus;
import com.sparta.store_api.domain.user.entity.User;
import com.sparta.store_api.global.exception.BusinessException;
import com.sparta.store_api.global.exception.ErrorCode;
import java.time.LocalDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;


class UserCouponTest {

    private static final Long USER_ID = 1L;
    private final LocalDateTime now = LocalDateTime.now();

    @Test
    @DisplayName("발급일 기준 : 만료 시간은 발급 시각 + 유효 일수, 그 시각부터 EXPIRED")
    void daysFromIssue() {

        UserCoupon userCoupon = UserCoupon.issue(daysFromIssue(7).build(), USER_ID, now);

        assertThat(userCoupon.getExpiresAt()).isEqualTo(now.plusDays(7));
        assertThat(userCoupon.statusAt(now)).isEqualTo(UserCouponStatus.AVAILABLE);
        assertThat(userCoupon.statusAt(now.plusDays(7).minusSeconds(1))).isEqualTo(UserCouponStatus.AVAILABLE);
        assertThat(userCoupon.statusAt(now.plusDays(7))).isEqualTo(UserCouponStatus.EXPIRED);
    }

    @Test
    @DisplayName("생성일 기준 : 늦게 발급받아도 만료 시간은 정책의 종료일")
    void daysFromCreation() {

        Coupon coupon = coupon().expirationType(ExpirationType.DAYS_FROM_CREATION).validDays(30).build();

        UserCoupon userCoupon = UserCoupon.issue(coupon, USER_ID, now.plusDays(20));

        assertThat(userCoupon.getExpiresAt()).isEqualTo(coupon.getEndDate());
    }

    @Test
    @DisplayName("고정 기간 : 시작일 전에도 발급되지만 NOT_STARTED, 시작일부터 AVAILABLE")
    void fixedPeriodBeforeStart() {

        UserCoupon userCoupon = UserCoupon.issue(fixedPeriod(now.plusDays(1), now.plusDays(10)), USER_ID, now);

        assertThat(userCoupon.statusAt(now)).isEqualTo(UserCouponStatus.NOT_STARTED);
        assertThat(userCoupon.statusAt(now.plusDays(1))).isEqualTo(UserCouponStatus.AVAILABLE);
        assertThat(userCoupon.statusAt(now.plusDays(10))).isEqualTo(UserCouponStatus.EXPIRED);
    }

    @Test
    @DisplayName("종료일이 지난 쿠폰은 발급 거부, 발급 수량은 그대로다.")
    void issuedAfterEnd() {

        Coupon coupon = fixedPeriod(now.minusDays(1), now.plusDays(1));

        assertIssueFails(coupon, now.plusDays(1), ErrorCode.COUPON_NOT_ISSUABLE);
        assertThat(coupon.getIssuedQuantity()).isZero();
    }

    @Test
    @DisplayName("총 수량만큼 발급되면 COUPON_SOLD_OUT, 수량이 null이면 제한 없음")
    void totalQuantity() {

        Coupon limited = daysFromIssue(7).totalQuantity(1).build();
        UserCoupon.issue(limited, USER_ID, now);
        assertIssueFails(limited, now, ErrorCode.COUPON_SOLD_OUT);
        assertThat(limited.getIssuedQuantity()).isEqualTo(1);

        Coupon unlimited = daysFromIssue(7).build();
        for (long userId = 1; userId <= 100; userId++) {
            UserCoupon.issue(unlimited, userId, now);
        }

        assertThat(unlimited.getIssuedQuantity()).isEqualTo(100);
    }

    private Coupon.CouponBuilder coupon() {
        return Coupon.builder()
            .name("테스트 쿠폰")
            .type(CouponType.FIXED_AMOUNT)
            .discountValue(3000)
            .minOrderAmount(0)
            .targetType(CouponTargetType.ALL);
    }

    private Coupon.CouponBuilder daysFromIssue(int validDays) {
        return coupon().expirationType(ExpirationType.DAYS_FROM_ISSUE).validDays(validDays);
    }

    private Coupon fixedPeriod(LocalDateTime start, LocalDateTime end) {
        return coupon().expirationType(ExpirationType.FIXED_PERIOD).startDate(start).endDate(end).build();
    }

    private void assertIssueFails(Coupon coupon, LocalDateTime issuedAt, ErrorCode expected) {
        assertThatThrownBy(() -> UserCoupon.issue(coupon, USER_ID, issuedAt))
            .isInstanceOfSatisfying(BusinessException.class,
                e -> assertThat(e.getErrorCode()).isEqualTo(expected));
    }
}
