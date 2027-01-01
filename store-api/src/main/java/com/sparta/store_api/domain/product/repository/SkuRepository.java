package com.sparta.store_api.domain.product.repository;

import com.sparta.store_api.domain.product.entity.Sku;
import io.lettuce.core.dynamic.annotation.Param;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface SkuRepository extends JpaRepository<Sku, Long> {

    List<Sku> findByProductIdOrderByIdAsc(Long productId);

    // 재고를 바꾸기 전에 잠근다.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Sku s where s.id in :ids order by s.id")
    List<Sku> findAllByIdForUpdate(@Param("ids") Collection<Long> ids);
}
