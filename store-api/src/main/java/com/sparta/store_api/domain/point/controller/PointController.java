package com.sparta.store_api.domain.point.controller;

import com.sparta.store_api.domain.point.dto.PointBalanceResponse;
import com.sparta.store_api.domain.point.service.PointService;
import com.sparta.store_api.global.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "포인트", description = "[PNT-03] 포인트 잔액과 원장")
@RestController
@RequestMapping("/api/points")
@RequiredArgsConstructor
public class PointController {

    private final PointService pointService;

    @Operation(summary = "내 포인트 잔액과 최근 원장 20건")
    @GetMapping("/me")
    public ApiResponse<PointBalanceResponse> getMyPoint(@AuthenticationPrincipal long userId) {
        return ApiResponse.success(pointService.getMyPoint(userId));
    }
}
