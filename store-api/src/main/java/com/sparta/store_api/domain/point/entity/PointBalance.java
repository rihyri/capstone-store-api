package com.sparta.store_api.domain.point.entity;

import com.sparta.store_api.global.entity.BaseTimeEntity;
import com.sparta.store_api.global.exception.BusinessException;
import com.sparta.store_api.global.exception.ErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "point_balance")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PointBalance extends BaseTimeEntity {

    @Id
    @Column(name = "user_id")
    private Long userId;

    @Column(nullable = false)
    private int balance;

    public static PointBalance create(Long userId) {
        PointBalance pointBalance = new PointBalance();
        pointBalance.userId = userId;
        pointBalance.balance = 0;
        return pointBalance;
    }

    public int increase(int amount) {

        validatePositive(amount);
        this.balance += amount;
        return this.balance;
    }

    public int decrease(int amount) {

        validatePositive(amount);

        if (this.balance < amount) {
            throw new BusinessException(ErrorCode.INSUFFICIENT_POINT);
        }

        this.balance -= amount;
        return this.balance;
    }

    private static void validatePositive(int amount) {

        if (amount <= 0) {
            throw new IllegalArgumentException("포인트 금액은 0보다 커야 합니다.");
        }
    }
}
