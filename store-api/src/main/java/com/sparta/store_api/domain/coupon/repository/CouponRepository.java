package com.sparta.store_api.domain.coupon.repository;

import com.sparta.store_api.domain.coupon.entity.Coupon;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CouponRepository extends JpaRepository<Coupon, Long> {

}
