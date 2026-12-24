package com.sparta.store_api.domain.point.repository;

import com.sparta.store_api.domain.point.entity.PointLedger;
import io.lettuce.core.dynamic.annotation.Param;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface PointLedgerRepository extends JpaRepository<PointLedger, Long> {

    // 최근 원장 20건
    List<PointLedger> findTop20ByUserIdOrderByIdDesc(Long userId);

    // 원장 합계 : 잔액과 비교하는 기준 값
    @Query("select coalesce(sum(l.amount), 0) from PointLedger l where l.userId = :userId")
    long sumAmountByUserId(@Param("userId") Long userId);
}
