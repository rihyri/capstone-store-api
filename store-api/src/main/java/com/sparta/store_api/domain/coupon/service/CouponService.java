package com.sparta.store_api.domain.coupon.service;

import com.sparta.store_api.domain.coupon.dto.request.CouponCreateRequest;
import com.sparta.store_api.domain.coupon.dto.response.CouponAdminResponse;
import com.sparta.store_api.domain.coupon.entity.Coupon;
import com.sparta.store_api.domain.coupon.entity.CouponTargetType;
import com.sparta.store_api.domain.coupon.repository.CouponRepository;
import com.sparta.store_api.domain.product.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CouponService {

    private final CouponRepository couponRepository;
    private final ProductService productService;

    @Transactional
    public CouponAdminResponse create(CouponCreateRequest request) {

        Coupon coupon = Coupon.builder()
            .name(request.name())
            .type(request.type())
            .discountValue(request.discountValue())
            .maxDiscount(request.maxDiscount())
            .minOrderAmount(request.minOrderAmount())
            .expirationType(request.expirationType())
            .validDays(request.validDays())
            .startDate(request.startDate())
            .endDate(request.endDate())
            .targetType(request.targetType())
            .targetValue(request.targetValue())
            .totalQuantity(request.totalQuantity())
            .build();

        if (coupon.getTargetType() == CouponTargetType.PRODUCT) {
            productService.validateExists(Long.valueOf(coupon.getTargetValue()));
        }

        return CouponAdminResponse.from(couponRepository.save(coupon));
    }
}
