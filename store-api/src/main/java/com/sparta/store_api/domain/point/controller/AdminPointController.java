package com.sparta.store_api.domain.point.controller;

import com.sparta.store_api.domain.point.dto.response.PointChargeResponse;
import com.sparta.store_api.domain.point.service.PointChargeService;
import com.sparta.store_api.global.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "관리자 - 포인트", description = "[PNT-01] 포인트 충전 승인")
@RestController
@RequestMapping("/api/admin/points")
@RequiredArgsConstructor
public class AdminPointController {

    private final PointChargeService pointChargeService;

    @Operation(summary = "포인트 충전 승인")
    @PatchMapping("/charges/{chargeId}/approve")
    public ApiResponse<PointChargeResponse> approveCharge(
        @AuthenticationPrincipal long adminId,
        @PathVariable Long chargeId
    ) {
        return ApiResponse.success(pointChargeService.approve(adminId, chargeId));
    }
}
