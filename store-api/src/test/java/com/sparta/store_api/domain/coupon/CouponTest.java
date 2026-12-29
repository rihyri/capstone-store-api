package com.sparta.store_api.domain.coupon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sparta.store_api.domain.coupon.entity.Coupon;
import com.sparta.store_api.domain.coupon.entity.CouponTargetType;
import com.sparta.store_api.domain.coupon.entity.CouponType;
import com.sparta.store_api.domain.coupon.entity.ExpirationType;
import com.sparta.store_api.global.exception.BusinessException;
import com.sparta.store_api.global.exception.ErrorCode;
import java.time.LocalDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CouponTest {

    private final LocalDateTime now = LocalDateTime.now();

    @Test
    @DisplayName("정률 쿠폰 : 최대 할인 금액이 없거나 100%를 넘으면 거부")
    void percentageRules() {
        assertInvalid(valid().type(CouponType.PERCENTAGE).discountValue(15));
        assertInvalid(valid().type(CouponType.PERCENTAGE).discountValue(101).maxDiscount(10000));
    }

    @Test
    @DisplayName("정액 쿠폰 : 최대 할인 금액을 지정하면 거부")
    void fixedAmountRules() {
        assertInvalid(valid().maxDiscount(10000));
    }

    @Test
    @DisplayName("생성일 · 발급일 기준 : 유효 일수가 없거나 날짜를 함께 지정하면 거부")
    void daysRules() {
        assertInvalid(valid().validDays(null));
        assertInvalid(valid().expirationType(ExpirationType.DAYS_FROM_CREATION).validDays(null));
        assertInvalid(valid().endDate(now.plusDays(1)));
    }

    @Test
    @DisplayName("고정 기간 : 날짜 누락, 순서 뒤집힘, 이미 끝난 기간, 유효 일수 지정은 거부")
    void fixedPeriodRules() {
        assertInvalid(fixedPeriod(now, null));
        assertInvalid(fixedPeriod(now.plusDays(2), now.plusDays(1)));
        assertInvalid(fixedPeriod(now.minusDays(2), now.minusDays(1)));
        assertInvalid(fixedPeriod(now, now.plusDays(1)).validDays(7));
    }

    @Test
    @DisplayName("적용 대상 : 전체인데 값이 있거나, 카테고리 · 상품인데 값이 틀리면 거부")
    void targetRules() {
        assertInvalid(valid().targetValue("전자기기"));
        assertInvalid(valid().targetType(CouponTargetType.CATEGORY));
        assertInvalid(valid().targetType(CouponTargetType.CATEGORY).targetValue(" "));
        assertInvalid(valid().targetType(CouponTargetType.PRODUCT).targetValue("전자기기"));
        assertInvalid(valid().targetType(CouponTargetType.PRODUCT).targetValue("007"));
    }

    @Test
    @DisplayName("생성일 기준 쿠폰은 만들 때 시작일과 종료일이 정해진다.")
    void creationPeriodIsFixedOnCreate() {
        Coupon coupon = valid().expirationType(ExpirationType.DAYS_FROM_CREATION).validDays(30).build();

        assertThat(coupon.getStartDate()).isNotNull();
        assertThat(coupon.getEndDate()).isEqualTo(coupon.getStartDate().plusDays(30));
    }

    private Coupon.CouponBuilder valid() {
        return Coupon.builder()
            .name("테스트 쿠폰")
            .type(CouponType.FIXED_AMOUNT)
            .discountValue(3000)
            .minOrderAmount(0)
            .expirationType(ExpirationType.DAYS_FROM_CREATION)
            .validDays(7)
            .targetType(CouponTargetType.ALL);
    }

    private Coupon.CouponBuilder fixedPeriod(LocalDateTime start, LocalDateTime end) {
        return valid().expirationType(ExpirationType.FIXED_PERIOD).validDays(null).startDate(start).endDate(end);
    }

    private void assertInvalid(Coupon.CouponBuilder builder) {
        assertThatThrownBy(builder::build)
            .isInstanceOfSatisfying(BusinessException.class,
                e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.INVALID_COUPON_POLICY));
    }
}
