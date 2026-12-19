package com.sparta.store_api.domain.product.repository;

import com.sparta.store_api.domain.product.entity.ProductHistory;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductHistoryRepository extends JpaRepository<ProductHistory, Long> {

    List<ProductHistory> findByProductIdOrderByIdAsc(Long productId);
}
