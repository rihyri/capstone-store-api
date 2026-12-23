package com.sparta.store_api.domain.product.dto.request;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;

// 상품 목록 정렬
@Getter
@RequiredArgsConstructor
public enum ProductSort {

    LATEST(Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"))),
    PRICE_ASC(Sort.by(Sort.Order.asc("price"), Sort.Order.desc("id"))),
    PRICE_DESC(Sort.by(Sort.Order.desc("price"), Sort.Order.desc("id"))),
    SALES(Sort.by(Sort.Order.desc("salesCount"), Sort.Order.desc("id")));

    private final Sort sort;
}
