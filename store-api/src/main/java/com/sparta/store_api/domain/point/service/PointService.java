package com.sparta.store_api.domain.point.service;

import com.sparta.store_api.domain.point.dto.response.PointBalanceResponse;
import com.sparta.store_api.domain.point.entity.LedgerType;
import com.sparta.store_api.domain.point.entity.PointBalance;
import com.sparta.store_api.domain.point.entity.PointLedger;
import com.sparta.store_api.domain.point.entity.PointType;
import com.sparta.store_api.domain.point.repository.PointBalanceRepository;
import com.sparta.store_api.domain.point.repository.PointLedgerRepository;
import com.sparta.store_api.global.exception.BusinessException;
import com.sparta.store_api.global.exception.ErrorCode;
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

    // 주문 결제에 사용 : 소멸일이 가까운 포인트부터 차감
    @Transactional
    public void use(Long userId, int amount, Long orderId) {

        if (amount <= 0) {
            throw new IllegalArgumentException("포인트 금액은 0보다 커야 합니다.");
        }

        // 1. 잔액 행 잠금 : 같은 회원의 다른 포인트 변경은 여기서 대기
        PointBalance balance = balanceRepository.findByUserIdForUpdate(userId)
            .orElseThrow(() -> new BusinessException(ErrorCode.INSUFFICIENT_POINT));

        // 2. 쓸 수 있는 증가 행을 소멸일 순으로 조회, 합계가 부족하면 아무것도 바꾸지 않고 거부한다.
        List<PointLedger> credits = ledgerRepository.findUsableCreditsForUpdate(userId, LocalDateTime.now());
        long usable = credits.stream().mapToLong(PointLedger::getRemainingAmount).sum();

        if (usable < amount) {
            throw new BusinessException(ErrorCode.INSUFFICIENT_POINT);
        }

        // 3. 앞에서부터 필요한 만큼 꺼내 쓰기
        int left = amount;

        for (PointLedger credit : credits) {

            if (left == 0) {
                break;
            }

            int used = Math.min(left, credit.getRemainingAmount());
            debit(balance, credit, used, orderId);
            left -= used;
        }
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

    // 감소 공통 : 증가 행 잔여 금액 차감 → 잔액 감소 → 그 결과 잔액으로 USE행 기록
    private void debit(PointBalance balance, PointLedger credit, int amount, Long orderId) {
        credit.consume(amount);
        int balanceAfter = balance.decrease(amount);
        ledgerRepository.save(PointLedger.debit(
            balance.getUserId(), credit.getPointType(), LedgerType.USE, amount,
            balanceAfter, credit.getId(), orderId
        ));
    }

    private PointBalance getOrCreateBalance(Long userId) {
        balanceRepository.createIfAbsent(userId);
        return balanceRepository.findByUserIdForUpdate(userId).orElseThrow();
    }
}
