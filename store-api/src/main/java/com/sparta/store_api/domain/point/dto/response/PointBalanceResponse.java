package com.sparta.store_api.domain.point.dto.response;

import com.sparta.store_api.domain.point.entity.LedgerType;
import com.sparta.store_api.domain.point.entity.PointLedger;
import com.sparta.store_api.domain.point.entity.PointType;
import java.time.LocalDateTime;
import java.util.List;

public record PointBalanceResponse(int balance, List<LedgerResponse> recentLedgers) {

    public static PointBalanceResponse of(int balance, List<PointLedger> ledgers) {
        return new PointBalanceResponse(balance, ledgers.stream().map(LedgerResponse::from).toList());
    }

    public record LedgerResponse (
        Long ledgerId,
        LedgerType type,
        PointType pointType,
        int amount,
        int balanceAfter,
        Long orderId,
        LocalDateTime expiresAt,
        LocalDateTime createdAt
    ) {
        public static LedgerResponse from(PointLedger ledger) {
            return new LedgerResponse(
                ledger.getId(),
                ledger.getType(),
                ledger.getPointType(),
                ledger.getAmount(),
                ledger.getBalanceAfter(),
                ledger.getOrderId(),
                ledger.getExpiresAt(),
                ledger.getCreatedAt()
            );
        }
    }


}
