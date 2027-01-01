package com.sparta.store_api.domain.coupon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sparta.store_api.domain.coupon.dto.request.DiscountItem;
import com.sparta.store_api.domain.coupon.entity.Coupon;
import com.sparta.store_api.domain.coupon.entity.CouponTargetType;
import com.sparta.store_api.domain.coupon.entity.CouponType;
import com.sparta.store_api.domain.coupon.entity.ExpirationType;
import com.sparta.store_api.domain.coupon.entity.UserCoupon;
import com.sparta.store_api.domain.coupon.entity.UserCouponStatus;
import com.sparta.store_api.domain.coupon.service.UserCouponService;
import com.sparta.store_api.global.exception.BusinessException;
import com.sparta.store_api.global.exception.ErrorCode;
import java.time.LocalDateTime;
import java.util.List;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CouponDiscountTest {

    private static final List<DiscountItem> ITEMS = List.of(
        new DiscountItem(1L, "전자기기", 29900),
        new DiscountItem(2L, "사무용품", 15000));

    private final LocalDateTime now = LocalDateTime.now();

    @Test
    @DisplayName("정률 : 원 단위 미만은 버림")
    void percentage() {
        assertThat(percentage(15, 10000).build().calculateDiscount(ITEMS)).isEqualTo(6735);
        assertThat(percentage(33, 20000).build().calculateDiscount(ITEMS)).isEqualTo(14817);
        assertThat(percentage(15, 10000).build()
            .calculateDiscount(List.of(new DiscountItem(1L, "전자기기", 999)))).isEqualTo(149);
    }

    @Test
    @DisplayName("정률 : 최대 할인 금액을 넘지 않는다.")
    void percentageMix() {
        assertThat(percentage(50, 10000).build().calculateDiscount(ITEMS)).isEqualTo(10000);
    }

    @Test
    @DisplayName("정액 : 적용 대상 상품 금액을 넘지 않는다.")
    void fixedAmountCapped() {
        assertThat(fixed(3000).build().calculateDiscount(ITEMS)).isEqualTo(3000);
        assertThat(fixed(50000).build().calculateDiscount(ITEMS)).isEqualTo(44900);
    }

    @Test
    @DisplayName("카테고리, 상품 대상 : 해당 상품 금액에만 할인한다.")
    void target() {
        assertThat(percentage(10, 10000).targetType(CouponTargetType.CATEGORY).targetValue("전자기기").build()
            .calculateDiscount(ITEMS)).isEqualTo(2990);
        assertThat(percentage(10, 10000).targetType(CouponTargetType.PRODUCT).targetValue("2").build()
            .calculateDiscount(ITEMS)).isEqualTo(1500);
    }

    @Test
    @DisplayName("최소 주문 금액 미달, 대상 상품 없음 → COUPON_NOT_APPLICABLE")
    void notApplicable() {
        assertThat(fixed(3000).minOrderAmount(44900).build().calculateDiscount(ITEMS)).isEqualTo(3000);
        assertNotApplicable(() -> fixed(3000).minOrderAmount(44901).build().calculateDiscount(ITEMS));
        assertNotApplicable(() -> fixed(3000).targetType(CouponTargetType.CATEGORY).targetValue("식품").build()
            .calculateDiscount(ITEMS));
    }

    @Test
    @DisplayName("쿠폰 사용 : 한 번만, 만료 전에만 쓸 수 있다.")
    void use() {

        UserCoupon userCoupon = UserCoupon.issue(fixed(3000).build(), 1L, now);
        userCoupon.use(100L, now);

        assertThat(userCoupon.statusAt(now)).isEqualTo(UserCouponStatus.USED);
        assertThat(userCoupon.getOrderId()).isEqualTo(100L);
        assertNotApplicable(() -> userCoupon.use(101L, now));

        UserCoupon expired = UserCoupon.issue(fixed(3000).build(), 1L, now.minusDays(8));
        assertNotApplicable(() -> expired.use(100L, now));
    }

    private Coupon.CouponBuilder fixed(int amount) {
        return base().type(CouponType.FIXED_AMOUNT).discountValue(amount);
    }

    private Coupon.CouponBuilder percentage(int percent, int maxDiscount) {
        return base().type(CouponType.PERCENTAGE).discountValue(percent).maxDiscount(maxDiscount);
    }

    private Coupon.CouponBuilder base() {
        return Coupon.builder()
            .name("테스트 쿠폰")
            .minOrderAmount(0)
            .expirationType(ExpirationType.DAYS_FROM_ISSUE)
            .validDays(7)
            .targetType(CouponTargetType.ALL);
    }

    private void assertNotApplicable(ThrowingCallable callable) {
        assertThatThrownBy(callable)
            .isInstanceOfSatisfying(BusinessException.class,
                e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.COUPON_NOT_APPLICABLE));
    }
}
