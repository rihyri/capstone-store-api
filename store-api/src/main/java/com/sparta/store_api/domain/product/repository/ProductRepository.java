package com.sparta.store_api.domain.product.repository;

import com.sparta.store_api.domain.product.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<Product, Long> {
}
