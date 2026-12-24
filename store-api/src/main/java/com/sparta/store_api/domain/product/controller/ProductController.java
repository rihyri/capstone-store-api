package com.sparta.store_api.domain.product.controller;

import com.sparta.store_api.domain.product.dto.request.ProductSort;
import com.sparta.store_api.domain.product.dto.response.ProductDetailResponse;
import com.sparta.store_api.domain.product.dto.response.ProductSummaryResponse;
import com.sparta.store_api.domain.product.service.ProductService;
import com.sparta.store_api.global.response.ApiResponse;
import com.sparta.store_api.global.response.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "상품", description = "[PRD-02] 상품 목록과 상세 조회")
@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    @Operation(summary = "상품 목록 (페이지 크기 20, 판매 종료 제외")
    @GetMapping
    public ApiResponse<PageResponse<ProductSummaryResponse>> getProducts (
        @RequestParam(required = false) String category,
        @RequestParam(defaultValue = "LATEST")ProductSort sort,
        @RequestParam(defaultValue = "0") @PositiveOrZero int page
    ) {
        return ApiResponse.success(productService.getProducts(category, sort, page));
    }

    @Operation(summary = "상품 상세 (재고는 품절 / 품절 임박만 표시, 판매 종료 상품도 조회 가능")
    @GetMapping("/{productId}")
    public ApiResponse<ProductDetailResponse> getProduct(@PathVariable Long productId) {
        return ApiResponse.success(productService.getProduct(productId));
    }
}
