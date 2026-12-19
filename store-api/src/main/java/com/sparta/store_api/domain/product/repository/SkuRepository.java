package com.sparta.store_api.domain.product.repository;

import com.sparta.store_api.domain.product.entity.Sku;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SkuRepository extends JpaRepository<Sku, Long> {

    List<Sku> findByProductIdOrderByIdAsc(Long productId);
}
