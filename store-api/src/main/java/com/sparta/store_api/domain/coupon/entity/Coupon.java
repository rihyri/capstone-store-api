package com.sparta.store_api.domain.coupon.entity;

import com.sparta.store_api.global.entity.BaseTimeEntity;
import com.sparta.store_api.global.exception.BusinessException;
import com.sparta.store_api.global.exception.ErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

// 쿠폰 정책 (회원에게 발급된 쿠폰은 UserCoupon)
@Entity
@Table(name = "coupon")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Coupon extends BaseTimeEntity{

    // 앞자리 0 금지
    private static final String PRODUCT_ID_PATTERN = "[1-9]\\d{0,17}";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private CouponType type;

    // 정액이면 원, 정률이면 %
    @Column(name = "discount_value", nullable = false)
    private int discountValue;

    @Column(name = "max_discount")
    private Integer maxDiscount;

    @Column(name = "min_order_amount", nullable = false)
    private int minOrderAmount;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "expiration_type", nullable = false, length = 30)
    private ExpirationType expirationType;

    @Column(name = "valid_days")
    private Integer validDays;

    @Column(name = "start_date")
    private LocalDateTime startDate;

    @Column(name = "end_date")
    private LocalDateTime endDate;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "target_type", nullable = false, length = 20)
    private CouponTargetType targetType;

    @Column(name = "target_value", length = 50)
    private String targetValue;

    @Column(name = "total_quantity")
    private Integer totalQuantity;

    @Column(name = "issued_quantity", nullable = false)
    private int issuedQuantity;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private CouponStatus status;

    @Builder
    private Coupon(String name, CouponType type, int discountValue, Integer maxDiscount, int minOrderAmount,
        ExpirationType expirationType, Integer validDays, LocalDateTime startDate, LocalDateTime endDate,
        CouponTargetType targetType, String targetValue, Integer totalQuantity) {

        validateDiscount(type, discountValue, maxDiscount);
        validatePeriod(expirationType, validDays, startDate, endDate);
        validateTarget(targetType, targetValue);

        this.name = name;
        this.type = type;
        this.discountValue = discountValue;
        this.maxDiscount = maxDiscount;
        this.minOrderAmount = minOrderAmount;
        this.expirationType = expirationType;
        this.validDays = validDays;
        this.startDate = startDate;
        this.endDate = endDate;
        this.targetType = targetType;
        this.targetValue= targetValue;
        this.totalQuantity = totalQuantity;
        this.issuedQuantity = 0;
        this.status = CouponStatus.ACTIVE;

        if (expirationType == ExpirationType.DAYS_FROM_CREATION) {
            this.startDate = LocalDateTime.now();
            this.endDate = this.startDate.plusDays(validDays);
        }
    }

    private static void validateDiscount(CouponType type, int discountValue, Integer maxDiscount) {

        check(discountValue > 0, "할인 값은 0보다 커야 합니다.");

        switch(type) {
            case FIXED_AMOUNT -> check(maxDiscount == null, "정액 쿠폰에는 최대 할인 금액을 지정할 수 없습니다.");
            case PERCENTAGE -> {
                check (discountValue <= 100, "할인율은 100% 이하입니다.");
                check (maxDiscount != null && maxDiscount > 0, "정률 쿠폰은 최대 할인 금액이 필요합니다.");
            }
        }
    }

    private static void validatePeriod(ExpirationType type, Integer validDays, LocalDateTime startDate, LocalDateTime endDate) {

        switch (type) {
            case DAYS_FROM_CREATION, DAYS_FROM_ISSUE -> {
                check(validDays != null && validDays > 0, "유효 일수가 필요합니다.");
                check(startDate == null && endDate == null, "시작일과 종료일은 고정 기간 쿠폰에만 지정합니다.");
            }

            case FIXED_PERIOD -> {
                check(validDays == null, "고정 기간 쿠폰에는 유효 일수를 지정할 수 없습니다.");
                check(startDate != null && endDate != null, "고정 기간 쿠폰은 시작일과 종료일이 필요합니다.");
                check(startDate.isBefore(endDate), "종료일은 시작일보다 뒤여야 합니다.");
                check(endDate.isAfter(LocalDateTime.now()), "종료일이 이미 지났습니다.");
            }
        }
    }

    private static void validateTarget(CouponTargetType type, String targetValue) {

        switch (type) {
            case ALL -> check(targetValue == null, "전체 대상 쿠폰에는 값을 지정할 수 없습니다.");
            case CATEGORY -> check(targetValue != null && !targetValue.isBlank(), "카테고리 이름이 필요합니다.");
            case PRODUCT -> check(targetValue != null && targetValue.matches(PRODUCT_ID_PATTERN), "상품 ID가 올바르지 않습니다.");
        }
    }

    private static void check(boolean valid, String message) {

        if (!valid) {
            throw new BusinessException(ErrorCode.INVALID_COUPON_POLICY, message);
        }
    }

    // 1장 발급 : 발급 가능 여부 확인 → 이 회원에게 적용될 만료 시간 반환
    LocalDateTime issue (LocalDateTime issuedAt) {

        if (status != CouponStatus.ACTIVE || (endDate != null && !endDate.isAfter(issuedAt))) {
            throw new BusinessException(ErrorCode.COUPON_NOT_ISSUABLE);
        }

        if (totalQuantity != null && issuedQuantity >= totalQuantity) {
            throw new BusinessException(ErrorCode.COUPON_SOLD_OUT);
        }

        this.issuedQuantity++;

        return (expirationType == ExpirationType.DAYS_FROM_ISSUE) ? issuedAt.plusDays(validDays) : endDate;
    }

    boolean isBeforeStart(LocalDateTime now) {
        return startDate != null && now.isBefore(startDate);
    }
}
