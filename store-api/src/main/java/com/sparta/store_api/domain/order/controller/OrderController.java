package com.sparta.store_api.domain.order.controller;

import com.sparta.store_api.domain.order.dto.request.OrderCreateRequest;
import com.sparta.store_api.domain.order.dto.response.OrderResponse;
import com.sparta.store_api.domain.order.service.OrderFacade;
import com.sparta.store_api.global.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "주문",description = "[ORD-01] 주문 생성")
@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderFacade orderFacade;

    @Operation(summary = "주문 생성 (재고 차감 → 쿠폰 사용 → 포인트 차감 → 확장")
    @PostMapping
    public ResponseEntity<ApiResponse<OrderResponse>> create (
        @AuthenticationPrincipal long userId,
        @Valid @RequestBody OrderCreateRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.success(orderFacade.create(userId, request)));
    }
}
