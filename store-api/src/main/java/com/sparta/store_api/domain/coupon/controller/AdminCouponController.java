package com.sparta.store_api.domain.coupon.controller;

import com.sparta.store_api.domain.coupon.dto.request.CouponCreateRequest;
import com.sparta.store_api.domain.coupon.dto.response.CouponAdminResponse;
import com.sparta.store_api.domain.coupon.service.CouponService;
import com.sparta.store_api.global.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "관리자 - 쿠폰", description = "[CPN-01] 쿠폰 정책 생성")
@RestController
@RequestMapping("/api/admin/coupons")
@RequiredArgsConstructor
public class AdminCouponController {

    private final CouponService couponService;

    @Operation(summary = "쿠폰 정책 생성")
    @PostMapping
    public ResponseEntity<ApiResponse<CouponAdminResponse>> create(
        @Valid @RequestBody CouponCreateRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.success(couponService.create(request)));
    }
}
