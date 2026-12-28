package com.sparta.store_api.domain.point.repository;

import com.sparta.store_api.domain.point.entity.PointBalance;
import io.lettuce.core.dynamic.annotation.Param;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface PointBalanceRepository extends JpaRepository<PointBalance, Long> {

    // 잔액을 바꾸기 전에 반드시 이 메서드로잠근다.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from PointBalance b where b.userId = :userId")
    Optional<PointBalance> findByUserIdForUpdate(@Param("userId") Long userId);

    // 잔액 행이 없으면 0원으로 생성, 있으면 아무것도 바꾸지 않는다.
    @Modifying
    @Query(value = """
        insert into point_balance (user_id, balance) values (:userId, 0)
        on duplicate key update user_id = user_id
        """, nativeQuery = true)
    void createIfAbsent(@Param("userId") Long userId);
}
