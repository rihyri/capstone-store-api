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
import org.springframework.web.bind.annotation.PostMapping;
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
}
