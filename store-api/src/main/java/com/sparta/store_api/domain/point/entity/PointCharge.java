package com.sparta.store_api.domain.point.entity;

import com.sparta.store_api.global.entity.BaseTimeEntity;
import com.sparta.store_api.global.exception.BusinessException;
import com.sparta.store_api.global.exception.ErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

// 무통장 입금 충전 신청
@Entity
@Table(name = "point_charge")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PointCharge extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false)
    private int amount;

    @Column(name = "depositor_name", nullable = false, length = 20)
    private String depositorName;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private ChargeStatus status;

    @Column(name = "approved_by")
    private Long approvedBy;

    @Column(name = "approved_at")
    private LocalDateTime approvedAt;

    @Column(name = "ledger_id")
    private Long ledgerId;

    public static PointCharge request(Long userId, int amount, String depositorName) {
        PointCharge charge = new PointCharge();
        charge.userId = userId;
        charge.amount = amount;
        charge.depositorName = depositorName;
        charge.status = ChargeStatus.REQUESTED;
        return charge;
    }

    // 아직 신청 상태인지 확인, 이미 처리된 건이면 409
    public void validateApprovable() {

        if (this.status != ChargeStatus.REQUESTED) {
            throw new BusinessException(ErrorCode.ALREADY_PROCESSED_CHARGE);
        }
    }

    // 승인 처리
    public void approve(Long adminId, Long ledgerId) {
        validateApprovable();
        this.status = ChargeStatus.APPROVED;
        this.approvedBy = adminId;
        this.approvedAt = LocalDateTime.now();
        this.ledgerId = ledgerId;
    }
}
