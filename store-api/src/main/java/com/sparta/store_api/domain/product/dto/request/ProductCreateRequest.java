package com.sparta.store_api.domain.product.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;

public record ProductCreateRequest (

    @NotBlank(message = "상품명은 필수입니다.")
    @Size(max = 100, message = "상품명은 100자 이하입니다.")
    String name,

    @NotNull(message = "가격은 필수입니다.")
    @Positive(message = "가격은 0보다 커야 합니다.")
    Integer price,

    @NotBlank(message = "카테고리는 필수입니다.")
    @Size(max = 50, message = "카테고리는 50자 이하입니다.")
    String category,

    @NotBlank(message = "설명은 필수입니다.")
    String description,

    @NotBlank(message = "이미지 URL 은 필수입니다.")
    @Size(max = 500, message = "이미지 URL 은 500자 이하입니다.")
    String imageUrl,

    @NotEmpty(message = "태그는 1개 이상 필요합니다.")
    @Size(max = 10, message = "태그는 최대 10개입니다.")
    List<@NotBlank @Size(max = 30) String> tags,

    Map<String, Object> options,

    // 옵션이 없는 상품만 사용
    @PositiveOrZero(message = "재고는 0 이상입니다.")
    Integer stock
) {
}
