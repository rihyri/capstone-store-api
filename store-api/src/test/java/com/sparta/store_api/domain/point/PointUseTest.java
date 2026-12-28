package com.sparta.store_api.domain.point;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import com.sparta.store_api.domain.point.entity.LedgerType;
import com.sparta.store_api.domain.point.entity.PointBalance;
import com.sparta.store_api.domain.point.entity.PointLedger;
import com.sparta.store_api.domain.point.entity.PointType;
import com.sparta.store_api.domain.point.repository.PointBalanceRepository;
import com.sparta.store_api.domain.point.repository.PointLedgerRepository;
import com.sparta.store_api.domain.point.service.PointService;
import com.sparta.store_api.global.exception.BusinessException;
import com.sparta.store_api.global.exception.ErrorCode;
import jakarta.persistence.EntityManager;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
public class PointUseTest {

    private static final Long ORDER_ID = 1L;

    @Autowired
    PointService pointService;

    @Autowired
    PointBalanceRepository balanceRepository;

    @Autowired
    PointLedgerRepository ledgerRepository;

    @Autowired
    EntityManager em;

    private final LocalDateTime now = LocalDateTime.now();
    private Long userId;

    @BeforeEach
    void setUp() {
        userId = ThreadLocalRandom.current().nextLong(1_000_000_000L, Long.MAX_VALUE);
    }

    @Test
    @DisplayName("소멸일이 가까운 순으로 쓰고, 소멸일 없는 충전 포인트는 마지막에 쓴다.")
    void useInExpirationOrder() {

        PointLedger charge = give(PointType.CHARGE, LedgerType.CHARGE, 10000, null);
        PointLedger earn = give(PointType.EARN, LedgerType.EARN, 3000, now.plusDays(30));
        PointLedger event = give(PointType.EVENT, LedgerType.EARN, 2000, now.plusDays(7));

        flushAndClear();

        pointService.use(userId, 6000, ORDER_ID);

        flushAndClear();

        assertThat(useRows())
            .extracting(PointLedger::getPointType, PointLedger::getSourceLedgerId,
                PointLedger::getAmount, PointLedger::getBalanceAfter, PointLedger::getOrderId)
            .containsExactly(
                tuple(PointType.EVENT, event.getId(), -2000, 13000, ORDER_ID),
                tuple(PointType.EARN, earn.getId(), -3000, 10000, ORDER_ID),
                tuple(PointType.CHARGE, charge.getId(), -1000, 9000, ORDER_ID));

        assertThat(remaining(event)).isZero();
        assertThat(remaining(earn)).isZero();
        assertThat(remaining(charge)).isEqualTo(9000);
        assertBalance(9000);
    }

    @Test
    @DisplayName("첫 포인트로 충분하면 다음 포인트는 건드리지 않는다.")
    void useOnlyFirstCredit() {

        PointLedger event = give(PointType.EVENT, LedgerType.EARN, 2000, now.plusDays(7));
        PointLedger charge = give(PointType.CHARGE, LedgerType.CHARGE, 10000, null);

        flushAndClear();

        pointService.use(userId, 2000, ORDER_ID);
        flushAndClear();

        assertThat(useRows()).hasSize(1);
        assertThat(remaining(event)).isZero();
        assertThat(remaining(charge)).isEqualTo(10000);
        assertBalance(10000);
    }

    @Test
    @DisplayName("잔액이 부족하면 INSUFFICIENT_POINT, 잔액과 원장은 그대로다.")
    void insufficient() {

        PointLedger charge = give(PointType.CHARGE, LedgerType.CHARGE, 5000, null);
        flushAndClear();

        assertInsufficient(5001);

        assertThat(useRows()).isEmpty();
        assertThat(remaining(charge)).isEqualTo(5000);
        assertBalance(5000);
    }

    @Test
    @DisplayName("소멸일이 지난 포인트는 잠액에 남아 있어도 쓸 수 없다.")
    void expiredIsNotUsable() {

        PointLedger expired = give(PointType.EARN, LedgerType.EARN, 3000, now.minusDays(1));
        give(PointType.CHARGE, LedgerType.CHARGE, 5000, null);
        flushAndClear();

        pointService.use(userId, 5000, ORDER_ID);
        flushAndClear();

        assertThat(remaining(expired)).isEqualTo(3000);
        assertBalance(3000);
        assertInsufficient(1);
    }

    @Test
    @DisplayName("포인트를 받은 적 없는 회원이 사용하면 INSUFFICIENT_POINT")
    void noBalanceRow() {
        assertInsufficient(1000);
    }

    @Test
    @DisplayName("0원 이하 사용은 거부한다.")
    void rejectNonPositive() {
        assertThatThrownBy(() -> pointService.use(userId, 0, ORDER_ID))
            .isInstanceOf(IllegalArgumentException.class);
    }

    // 적립, 이벤트 지급 API 가 아직 없어서 테스트에서 직접 지급
    private PointLedger give(PointType pointType, LedgerType type, int amount, LocalDateTime expiresAt) {
        PointBalance balance = balanceRepository.findById(userId)
            .orElseGet(() -> balanceRepository.save(PointBalance.create(userId)));
        int balanceAfter = balance.increase(amount);
        return ledgerRepository.save(
            PointLedger.credit(userId, pointType, type, amount, balanceAfter, null, expiresAt)
        );
    }

    // 사용 행만 오래된 순으로
    private List<PointLedger> useRows() {
        return ledgerRepository.findTop20ByUserIdOrderByIdDesc(userId).reversed().stream()
            .filter(l -> l.getType() == LedgerType.USE)
            .toList();
    }

    private int remaining(PointLedger ledger) {
        return ledgerRepository.findById(ledger.getId()).orElseThrow().getRemainingAmount();
    }

    private void assertBalance(int expected) {
        assertThat(balanceRepository.findById(userId).orElseThrow().getBalance()).isEqualTo(
            expected);
        assertThat(ledgerRepository.sumAmountByUserId(userId)).isEqualTo(expected);
    }

    private void assertInsufficient(int amount) {
        assertThatThrownBy(() -> pointService.use(userId, amount, ORDER_ID))
            .isInstanceOfSatisfying(BusinessException.class,
                e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.INSUFFICIENT_POINT));
    }

    private void flushAndClear() {
        em.flush();
        em.clear();
    }
}
