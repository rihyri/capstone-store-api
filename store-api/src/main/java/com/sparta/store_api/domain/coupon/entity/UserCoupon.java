package com.sparta.store_api.domain.coupon.entity;

import com.sparta.store_api.global.exception.BusinessException;
import com.sparta.store_api.global.exception.ErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

// 회원에게 발급된 쿠폰 1장
@Entity
@Table(name = "user_coupon")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserCoupon {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "coupon_id", nullable = false)
    private Coupon coupon;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "issued_at", nullable = false)
    private LocalDateTime issuedAt;

    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;

    @Column(name = "used_at")
    private LocalDateTime usedAt;

    @Column(name = "order_id")
    private Long orderId;

    public static UserCoupon issue(Coupon coupon, Long userId, LocalDateTime issuedAt) {
        UserCoupon userCoupon = new UserCoupon();
        userCoupon.expiresAt = coupon.issue(issuedAt);
        userCoupon.coupon = coupon;
        userCoupon.userId = userId;
        userCoupon.issuedAt = issuedAt;
        return userCoupon;
    }

    public void use(Long orderId, LocalDateTime now) {

        String reason = switch (statusAt(now)) {
            case AVAILABLE -> null;
            case NOT_STARTED -> "아직 사용 기간이 아닌 쿠폰입니다.";
            case USED -> "이미 사용한 쿠폰입니다.";
            case EXPIRED -> "사용 기한이 지난 쿠폰입니다.";
        };

        if (reason != null) {
            throw new BusinessException(ErrorCode.COUPON_NOT_APPLICABLE, reason);
        }

        this.usedAt = now;
        this.orderId = orderId;
    }

    public UserCouponStatus statusAt(LocalDateTime now) {

        if (usedAt != null) {
            return UserCouponStatus.USED;
        }

        if (!expiresAt.isAfter(now)) {
            return UserCouponStatus.EXPIRED;
        }

        return coupon.isBeforeStart(now) ? UserCouponStatus.NOT_STARTED : UserCouponStatus.AVAILABLE;
    }
}
