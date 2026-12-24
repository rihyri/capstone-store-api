package com.sparta.store_api.domain.point.repository;

import com.sparta.store_api.domain.point.entity.PointBalance;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PointBalanceRepository extends JpaRepository<PointBalance, Long> {
}
