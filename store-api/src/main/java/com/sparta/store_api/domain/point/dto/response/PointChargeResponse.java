package com.sparta.store_api.domain.point.dto.response;

import com.sparta.store_api.domain.point.entity.ChargeStatus;
import com.sparta.store_api.domain.point.entity.PointCharge;
import java.time.LocalDateTime;

public record PointChargeResponse(
    Long chargeId,
    Long userId,
    int amount,
    String depositorName,
    ChargeStatus status,
    Long approvedBy,
    LocalDateTime approvedAt,
    LocalDateTime createdAt
) {

    public static PointChargeResponse from(PointCharge charge) {
        return new PointChargeResponse(
            charge.getId(),
            charge.getUserId(),
            charge.getAmount(),
            charge.getDepositorName(),
            charge.getStatus(),
            charge.getApprovedBy(),
            charge.getApprovedAt(),
            charge.getCreatedAt()
        );
    }
}
