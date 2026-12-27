package com.sparta.store_api.domain.point.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record PointChargeRequest(

    @NotNull(message = "충전 금액은 필수입니다.")
    @Min(value = 1_000, message = "충전 금액은 1,000원 이상입니다.")
    @Max(value = 1_000_000, message = "충전 금액은 1,000,000원 이하입니다.")
    Integer amount,

    @NotBlank(message = "입금자명은 필수입니다.")
    @Size(max = 20, message = "입금자명은 20자 이하입니다.")
    String depositorName
) {
}
