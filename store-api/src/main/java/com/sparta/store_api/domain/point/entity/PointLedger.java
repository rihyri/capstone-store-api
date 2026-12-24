package com.sparta.store_api.domain.point.entity;

import com.sparta.store_api.global.entity.BaseTimeEntity;
import com.sun.jdi.LongType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "point_ledger")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PointLedger extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "point_type", nullable = false, length = 20)
    private PointType pointType;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private LedgerType type;

    @Column(nullable = false)
    private int amount;

    @Column(name = "balance_after", nullable = false)
    private int balanceAfter;

    // 증가 행만 있음 : 아직 쓰지 않은 금액
    @Column(name = "remaining_amount")
    private Integer remainingAmount;

    // 감소 행만 있음 : 어느 증가 행에서 꺼내 썼는지
    @Column(name = "source_ledger_id")
    private Long  sourceLedgerId;

    @Column(name = "order_id")
    private Long orderId;

    @Column(name = "expires_at")
    private LocalDateTime expiresAt;

    // 증가 행 (충전, 적립, 반환) : amount 는 +
    public static PointLedger credit(Long userId, PointType pointType, LedgerType type, int amount,
        int balanceAfter, Long orderId, LocalDateTime expiresAt) {
        validate(type, true, amount);
        PointLedger ledger = new PointLedger();
        ledger.userId = userId;
        ledger.pointType = pointType;
        ledger.type = type;
        ledger.amount = amount;
        ledger.balanceAfter = balanceAfter;
        ledger.remainingAmount = amount;
        ledger.orderId = orderId;
        ledger.expiresAt = expiresAt;
        return ledger;
    }

    // 감소 행 (사용, 소멸) : amount를 양수로 받아 -로 저장
    public static PointLedger debit(Long userId, PointType pointType, LedgerType type, int amount,
        int balanceAfter, Long sourceLedgerId, Long orderId) {
        validate(type, false, amount);
        PointLedger ledger = new PointLedger();
        ledger.userId = userId;
        ledger.pointType = pointType;
        ledger.type = type;
        ledger.amount = -amount;
        ledger.balanceAfter = balanceAfter;
        ledger.sourceLedgerId = sourceLedgerId;
        ledger.orderId = orderId;
        return ledger;
    }

    // 증가 행에서 일부를 꺼내 씀
    public void consume(int amount) {

        if (remainingAmount == null || amount <= 0 || amount > remainingAmount) {
            throw new IllegalArgumentException("꺼내쓸 수 있는 금액을 넘었습니다.");
        }

        this.remainingAmount -= amount;
    }

    private static void validate(LedgerType type, boolean credit, int amount) {

        if (type.isCredit() != credit) {
            throw new IllegalArgumentException("원장 종류와 증감 방향이 맞지 않습니다. :" + type);
        }

        if (amount <= 0) {
            throw new IllegalArgumentException("포인트 금액은 0보다 커야 합니다.");
        }
    }
}
