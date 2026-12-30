package com.sparta.store_api.domain.coupon.service;

import com.sparta.store_api.domain.coupon.dto.response.UserCouponResponse;
import com.sparta.store_api.domain.coupon.entity.Coupon;
import com.sparta.store_api.domain.coupon.entity.UserCoupon;
import com.sparta.store_api.domain.coupon.repository.CouponRepository;
import com.sparta.store_api.domain.coupon.repository.UserCouponRepository;
import com.sparta.store_api.global.exception.BusinessException;
import com.sparta.store_api.global.exception.ErrorCode;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserCouponService {

    private final CouponRepository couponRepository;
    private final UserCouponRepository userCouponRepository;

    // 발급 : 정책 행 잠금 → 중복 확인 → 기간, 수량 확인과 수량 증가 → 저장
    @Transactional
    public UserCouponResponse issue(Long userId, Long couponId) {

        Coupon coupon = couponRepository.findByIdForUpdate(couponId)
            .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND_COUPON));

        if (userCouponRepository.existsByUserIdAndCouponId(userId, couponId)) {
            throw new BusinessException(ErrorCode.ALREADY_ISSUED_COUPON);
        }

        LocalDateTime now = LocalDateTime.now();
        UserCoupon userCoupon = userCouponRepository.save(UserCoupon.issue(coupon, userId, now));

        return UserCouponResponse.of(userCoupon, now);
    }

    // 내 쿠폰 전체: 만료, 사용 완료도 상태와 함께 보여 준다.
    public List<UserCouponResponse> getMyCoupons(Long userId) {
        LocalDateTime now = LocalDateTime.now();
        return userCouponRepository.findAllWithCoupon(userId).stream()
            .map(userCoupon -> UserCouponResponse.of(userCoupon, now))
            .toList();
    }
}
