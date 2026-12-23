package com.sparta.store_api.domain.product.repository;

import com.sparta.store_api.domain.product.entity.Product;
import com.sparta.store_api.domain.product.entity.ProductStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<Product, Long> {

    Page<Product> findByStatusNot(ProductStatus status, Pageable pageable);

    Page<Product> findByCategoryAndStatusNot(String category, ProductStatus status, Pageable pageable);
}
