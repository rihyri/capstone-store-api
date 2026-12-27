package com.sparta.store_api.domain.point.service;

import com.sparta.store_api.domain.point.dto.response.PointBalanceResponse;
import com.sparta.store_api.domain.point.entity.LedgerType;
import com.sparta.store_api.domain.point.entity.PointBalance;
import com.sparta.store_api.domain.point.entity.PointLedger;
import com.sparta.store_api.domain.point.entity.PointType;
import com.sparta.store_api.domain.point.repository.PointBalanceRepository;
import com.sparta.store_api.domain.point.repository.PointLedgerRepository;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PointService {

    private final PointBalanceRepository balanceRepository;
    private final PointLedgerRepository ledgerRepository;

    @Transactional
    public PointLedger charge(Long userId, int amount) {
        return credit(userId, PointType.CHARGE, LedgerType.CHARGE, amount, null, null);
    }

    // 내 잔액과 최근 원장 20건, 포인트를 받은 적 없으면 잔액 0
    public PointBalanceResponse getMyPoint(Long userId) {
        int balance = balanceRepository.findById(userId)
            .map(PointBalance::getBalance)
            .orElse(0);
        List<PointLedger> ledgers = ledgerRepository.findTop20ByUserIdOrderByIdDesc(userId);
        return PointBalanceResponse.of(balance, ledgers);
    }

    // 증가 공통 : 잔액 증가 → 그 결과 잔액으로 원장 기록
    private PointLedger credit(Long userId, PointType pointType, LedgerType type, int amount,
                               Long orderId, LocalDateTime expiresAt) {
        PointBalance balance = getOrCreateBalance(userId);
        int balanceAfter = balance.increase(amount);
        return ledgerRepository.save(
            PointLedger.credit(userId, pointType, type, amount, balanceAfter, orderId, expiresAt)
        );
    }

    private PointBalance getOrCreateBalance(Long userId) {
        return balanceRepository.findById(userId)
            .orElseGet(() -> balanceRepository.save(PointBalance.create(userId)));
    }
}
