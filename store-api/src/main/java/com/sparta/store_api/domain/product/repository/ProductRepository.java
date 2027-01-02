package com.sparta.store_api.domain.product.repository;

import com.sparta.store_api.domain.product.entity.Product;
import com.sparta.store_api.domain.product.entity.ProductStatus;
import io.lettuce.core.dynamic.annotation.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface ProductRepository extends JpaRepository<Product, Long> {

    Page<Product> findByStatusNot(ProductStatus status, Pageable pageable);

    Page<Product> findByCategoryAndStatusNot(String category, ProductStatus status, Pageable pageable);

    @Modifying
    @Query("update Product p set p.salesCount = p.salesCount + :quantity where p.id = :id")
    void increaseSalesCount(@Param("id") Long id, @Param("quantity") int quantity);
}
