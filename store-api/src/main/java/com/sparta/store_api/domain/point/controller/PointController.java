package com.sparta.store_api.domain.point.controller;

import com.sparta.store_api.domain.point.dto.request.PointChargeRequest;
import com.sparta.store_api.domain.point.dto.response.PointBalanceResponse;
import com.sparta.store_api.domain.point.dto.response.PointChargeResponse;
import com.sparta.store_api.domain.point.service.PointChargeService;
import com.sparta.store_api.domain.point.service.PointService;
import com.sparta.store_api.global.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "포인트", description = "[PNT-03] 포인트 잔액과 원장")
@RestController
@RequestMapping("/api/points")
@RequiredArgsConstructor
public class PointController {

    private final PointService pointService;
    private final PointChargeService pointChargeService;

    @Operation(summary = "내 포인트 잔액과 최근 원장 20건")
    @GetMapping("/me")
    public ApiResponse<PointBalanceResponse> getMyPoint(@AuthenticationPrincipal long userId) {
        return ApiResponse.success(pointService.getMyPoint(userId));
    }

    @Operation(summary = "포인트 충전 신청 (무통장 입금, 관리자 승인 전까지 잔액 미반영)")
    @PostMapping("/charges")
    public ResponseEntity<ApiResponse<PointChargeResponse>> requestCharge (
        @AuthenticationPrincipal long userId,
        @Valid @RequestBody PointChargeRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.success(pointChargeService.request(userId, request)));
    }
}
