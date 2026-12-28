package com.sparta.store_api.domain.point.repository;

import com.sparta.store_api.domain.point.entity.PointLedger;
import io.lettuce.core.dynamic.annotation.Param;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface PointLedgerRepository extends JpaRepository<PointLedger, Long> {

    // 최근 원장 20건
    List<PointLedger> findTop20ByUserIdOrderByIdDesc(Long userId);

    // 원장 합계 : 잔액과 비교하는 기준 값
    @Query("select coalesce(sum(l.amount), 0) from PointLedger l where l.userId = :userId")
    long sumAmountByUserId(@Param("userId") Long userId);

    // 쓸 수 있는 증가 행 : 소멸일 가까운 순 → 소멸일 없는 행
    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("""
        select l from PointLedger l
        where l.userId = :userId
          and l.remainingAmount > 0
          and (l.expiresAt is null or l.expiresAt > :now)
        order by case when l.expiresAt is null then 1 else 0 end, l.expiresAt, l.id
        """)
    List<PointLedger> findUsableCreditsForUpdate(@Param("userId") Long userId, @Param("now") LocalDateTime now);
}
