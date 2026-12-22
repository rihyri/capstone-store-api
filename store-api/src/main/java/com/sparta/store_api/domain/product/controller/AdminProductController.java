package com.sparta.store_api.domain.product.controller;

import com.sparta.store_api.domain.product.dto.request.ProductCreateRequest;
import com.sparta.store_api.domain.product.dto.response.ProductAdminResponse;
import com.sparta.store_api.domain.product.service.ProductService;
import com.sparta.store_api.global.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "관리자  - 상품", description = "[PRD-01] 상품 등록과 수정")
@RestController
@RequestMapping("/api/admin/products")
@RequiredArgsConstructor
public class AdminProductController {

    private final ProductService productService;

    @Operation(summary = "상품 등록 (옵션 JSON → SKU 자동 생성)")
    @PostMapping
    public ResponseEntity<ApiResponse<ProductAdminResponse>> register (
        @AuthenticationPrincipal long adminId,
        @Valid @RequestBody ProductCreateRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.success(productService.register(adminId, request)));
    }

    @Operation(summary = "상품 수정 (옵션 변경 시 option_key로 SKU 동기화)")
    @PutMapping("/{productId}")
    public ApiResponse<ProductAdminResponse> update (
        @AuthenticationPrincipal long adminId,
        @PathVariable Long productId,
        @Valid @RequestBody ProductCreateRequest request
    ) {
        return ApiResponse.success(productService.update(adminId, productId, request));
    }
}
