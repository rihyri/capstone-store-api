package com.sparta.store_api.domain.point;

import static org.assertj.core.api.Assertions.assertThat;

import com.sparta.store_api.domain.point.repository.PointBalanceRepository;
import com.sparta.store_api.domain.point.repository.PointLedgerRepository;
import com.sparta.store_api.domain.point.service.PointService;
import com.sparta.store_api.global.exception.BusinessException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.parameters.P;
import org.springframework.transaction.support.TransactionTemplate;

// 이번에는 @Transactional을 붙이지 않는다.
@SpringBootTest
public class PointConcurrencyTest {

    @Autowired
    PointService pointService;

    @Autowired
    PointBalanceRepository balanceRepository;

    @Autowired
    PointLedgerRepository ledgerRepository;

    @Autowired
    TransactionTemplate transactionTemplate;

    @Autowired
    JdbcTemplate jdbcTemplate;

    private Long userId;

    @BeforeEach
    void setUp() {
        userId = ThreadLocalRandom.current().nextLong(1_000_000_000L, Long.MAX_VALUE);
    }

    // 롤백이 없으니 직접 삭제한다.
    @AfterEach
    void cleanUp() {
        jdbcTemplate.update("DELETE FROM point_ledger WHERE user_id = ? AND source_ledger_id IS NOT NULL", userId);
        jdbcTemplate.update("DELETE FROM point_ledger WHERE user_id = ?", userId);
        jdbcTemplate.update("DELETE FROM point_balance WHERE user_id = ?", userId);
    }

    @Test
    @DisplayName("[PNT-04] 잔액 1만 원에서 8천 원을 동시에 2번 사용 → 1건만 성공")
    void onlyOneSucceeds() throws Exception {

        pointService.charge(userId, 10000);

        List<Boolean> results = runTogether(() -> tryUse(8000));

        assertThat(results).containsExactlyInAnyOrder(true, false);
        assertConsistent(2000);
    }

    @Test
    @DisplayName("다른 조회를 먼저 한 트랜잭션끼리 동시에 사용해도 증가 행의 잔여 금액이 맞다.")
    void consistentAfterEarlierRead() throws Exception {

        pointService.charge(userId, 10000);
        CyclicBarrier bothRead = new CyclicBarrier(2);

        List<Boolean> results = runTogether(() -> transactionTemplate.execute(status -> {
            ledgerRepository.sumAmountByUserId(userId);
            await(bothRead);
            pointService.use(userId, 4000, 1L);
            return true;
        }));

        assertThat(results).containsExactly(true, true);
        assertConsistent(2000);
    }

    @Test
    @DisplayName("첫 충전 2건이 동시에 승인되어도 둘 다 반영된다.")
    void firstChargeTogether() throws Exception {

        List<Boolean> results = runTogether(() -> {
            pointService.charge(userId, 5000);
            return true;
        });

        assertThat(results).containsExactly(true, true);
        assertConsistent(10000);
    }

    private boolean tryUse(int amount) {
        try {
            pointService.use(userId, amount, 1L);
            return true;
        } catch (BusinessException e) {
            return false;
        }
    }

    // 같은 작업을 스레드 2개로 동시에 시작
    private List<Boolean> runTogether(Callable<Boolean> task) throws Exception {

        CyclicBarrier start = new CyclicBarrier(2);

        try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
            List<Future<Boolean>> futures = new ArrayList<>();
            for (int i = 0; i < 2; i++) {
                futures.add(executor.submit(() -> {
                    await(start);
                    return task.call();
                }));
            }
            List<Boolean> results = new ArrayList<>();
            for (Future<Boolean> future : futures) {
                results.add(future.get(20, TimeUnit.SECONDS));
            }
            return results;
        }
    }

    private void await(CyclicBarrier barrier) {
        try {
            barrier.await(10, TimeUnit.SECONDS);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    // 잔액 = 원장 합계 = 증가 행 잔여 금액 합계
    private void assertConsistent(int expected) {
        assertThat(balanceRepository.findById(userId).orElseThrow().getBalance()).isEqualTo(expected);
        assertThat(ledgerRepository.sumAmountByUserId(userId)).isEqualTo(expected);
        Integer remaining = jdbcTemplate.queryForObject(
            "SELECT SUM(remaining_amount) FROM point_ledger WHERE user_id = ?", Integer.class, userId);
        assertThat(remaining).isEqualTo(expected);
    }
}
