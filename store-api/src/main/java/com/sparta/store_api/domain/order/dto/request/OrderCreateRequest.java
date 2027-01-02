package com.sparta.store_api.domain.order.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.hibernate.cache.spi.support.AbstractReadWriteAccess.Item;

public record OrderCreateRequest(

    // 클라이언트가 주문서마다 만드는 값 (UUID 권장), 같은 값으로는 한 번만 주문된다.
    @NotBlank(message = "주문 요청 키는 필수입니다.")
    @Size(max = 64, message = "주문 요청 키는 64자 이하입니다.")
    String orderKey,

    @NotEmpty(message = "주문 상품은 1개 이상 필요합니다.")
    @Size(max = 50, message = "주문 상품은 최대 50개입니다.")
    List<@NotNull @Valid Item> items,

    // 쿠폰을 쓰지 않으면 비움
    Long userCouponId,

    @NotBlank(message = "받는 사람은 필수입니다.")
    @Size(max = 20, message = "받는 사람은 20자 이하입니다.")
    String receiverName,

    @NotBlank(message = "연락처는 필수입니다.")
    @Pattern(regexp = "^010-\\d{4}-\\d{4}$", message = "연락처는 010-0000-0000 형식입니다.")
    String receiverPhone,

    @NotBlank(message = "주소는 필수입니다.")
    @Size(max = 255, message = "주소는 255자 이하입니다.")
    String address
) {

    public record Item(

       @NotNull(message = "SKU는 필수입니다.")
       Long skuId,

       @NotNull(message = "수량은 필수입니다.")
       @Positive(message = "수량은 1개 이상입니다.")
       @Max(value = 999, message = "수량은 999개 이하입니다.")
       Integer quantity
    ) {
    }
}
