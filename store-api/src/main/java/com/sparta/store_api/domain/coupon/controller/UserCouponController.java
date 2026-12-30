package com.sparta.store_api.domain.coupon.controller;

import com.sparta.store_api.domain.coupon.dto.response.UserCouponResponse;
import com.sparta.store_api.domain.coupon.service.UserCouponService;
import com.sparta.store_api.global.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "쿠폰", description = "[CPN-02] 쿠폰 발급과 내 쿠폰 조회")
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class UserCouponController {

    private final UserCouponService userCouponService;

    @Operation(summary = "쿠폰 발급 (회원당 1장)")
    @PostMapping("/coupons/{couponId}/issue")
    public ResponseEntity<ApiResponse<UserCouponResponse>> issue(
        @AuthenticationPrincipal long userId,
        @PathVariable Long couponId
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.success(userCouponService.issue(userId, couponId)));
    }

    @Operation(summary = "내 쿠폰 조회 (만료, 사용 완료 포함)")
    @GetMapping("/users/me/coupons")
    public ApiResponse<List<UserCouponResponse>> getMyCoupons(@AuthenticationPrincipal long userId) {
        return ApiResponse.success(userCouponService.getMyCoupons(userId));
    }
}
