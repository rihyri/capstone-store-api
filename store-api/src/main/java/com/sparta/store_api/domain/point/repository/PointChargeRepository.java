package com.sparta.store_api.domain.point.repository;

import com.sparta.store_api.domain.point.entity.PointCharge;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface PointChargeRepository extends JpaRepository<PointCharge, Long> {

    // SELECT ... FOR UPDATE : 다른 승인 요청 대기
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from PointCharge c where c.id = :id")
    Optional<PointCharge> findByIdForUpdate(@Param("id") Long id);
}
