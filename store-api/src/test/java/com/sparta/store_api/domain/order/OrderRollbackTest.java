package com.sparta.store_api.domain.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doAnswer;

import com.sparta.store_api.domain.coupon.entity.Coupon;
import com.sparta.store_api.domain.coupon.entity.CouponTargetType;
import com.sparta.store_api.domain.coupon.entity.CouponType;
import com.sparta.store_api.domain.coupon.entity.ExpirationType;
import com.sparta.store_api.domain.coupon.repository.CouponRepository;
import com.sparta.store_api.domain.coupon.service.UserCouponService;
import com.sparta.store_api.domain.order.dto.request.OrderCreateRequest;
import com.sparta.store_api.domain.order.service.OrderFacade;
import com.sparta.store_api.domain.point.service.PointService;
import com.sparta.store_api.domain.product.entity.Product;
import com.sparta.store_api.domain.product.entity.Sku;
import com.sparta.store_api.domain.product.repository.ProductRepository;
import com.sparta.store_api.domain.product.repository.SkuRepository;
import com.sparta.store_api.global.exception.BusinessException;
import com.sparta.store_api.global.exception.ErrorCode;
import java.security.Key;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

// @Transactional을 붙이지 않는다.
@SpringBootTest
class OrderRollbackTest {

    @Autowired
    OrderFacade orderFacade;

    @Autowired
    UserCouponService userCouponService;

    @Autowired
    ProductRepository productRepository;

    @Autowired
    SkuRepository skuRepository;

    @Autowired
    CouponRepository couponRepository;

    @Autowired
    JdbcTemplate jdbcTemplate;

    @MockitoSpyBean PointService pointService;

    private Long userId;
    private Long productId;
    private Long skuId;
    private Long otherSkuId;
    private Long couponId;
    private Long userCouponId;

    @BeforeEach
    void setUp() {
        userId = ThreadLocalRandom.current().nextLong(1_000_000_000L, Long.MAX_VALUE);

        Product product = productRepository.save(Product.create("마우스", 10000, "전자기기", "설명",
            "https://img.dailymall.com/mouse.png", List.of("무선"), null));
        productId = product.getId();
        skuId = skuRepository.save(Sku.create(product, "사이즈:M", Map.of("사이즈", "M"), 10)).getId();
        otherSkuId = skuRepository.save(Sku.create(product, "사이즈:L", Map.of("사이즈", "L"), 1)).getId();

        couponId = couponRepository.save(Coupon.builder()
            .name("테스트 쿠폰")
            .type(CouponType.FIXED_AMOUNT)
            .discountValue(3000)
            .minOrderAmount(20000)
            .expirationType(ExpirationType.DAYS_FROM_ISSUE)
            .validDays(7)
            .targetType(CouponTargetType.ALL)
            .build()).getId();
        userCouponId = userCouponService.issue(userId, couponId).userCouponId();

        pointService.charge(userId, 30000);
    }

    @AfterEach
    void cleanUp() {
        jdbcTemplate.update("DELETE h FROM order_status_history h JOIN orders o ON o.id = h.order_id WHERE o.user_id = ?", userId);
        jdbcTemplate.update("DELETE i FROM order_item i JOIN orders o ON o.id = i.order_id WHERE o.user_id = ?", userId);
        jdbcTemplate.update("DELETE FROM orders WHERE user_id = ?", userId);
        jdbcTemplate.update("DELETE FROM user_coupon WHERE coupon_id = ?", couponId);
        jdbcTemplate.update("DELETE FROM coupon WHERE id = ?", couponId);
        jdbcTemplate.update("DELETE FROM point_ledger WHERE user_id = ? AND source_ledger_id IS NOT NULL", userId);
        jdbcTemplate.update("DELETE FROM point_ledger WHERE user_id = ?", userId);
        jdbcTemplate.update("DELETE FROM point_balance WHERE user_id = ?", userId);
        jdbcTemplate.update("DELETE FROM product_history WHERE product_id = ?", productId);
        jdbcTemplate.update("DELETE FROM sku WHERE product_id = ?", productId);
        jdbcTemplate.update("DELETE FROM product WHERE id = ?", productId);
    }

    // 주문이 바뀌는 값 전부, 실패 전후로 이 값이 같으면 완전히 원복 된 것이다.
    private record State(int stock, int salesCount, int productHistories, int usedCoupons,
                         int balance, int remainingPoint, int ledgers, int orders) {
    }

    private State currentState() {
        return new State(
            count("SELECT SUM(stock) FROM sku WHERE product_id = ?", productId),
            count("SELECT sales_count FROM product WHERE id = ?", productId),
            count("SELECT COUNT(*) FROM product_history WHERE product_id = ?", productId),
            count("SELECT COUNT(*) FROM user_coupon WHERE user_id = ? AND used_at IS NOT NULL", userId),
            count("SELECT balance FROM point_balance WHERE user_id = ?", userId),
            count("SELECT SUM(remaining_amount) FROM point_ledger WHERE user_id = ?", userId),
            count("SELECT COUNT(*) FROM point_ledger WHERE user_id = ?", userId),
            count("SELECT COUNT(*) FROM orders WHERE user_id = ?", userId)
        );
    }

    @Test
    @DisplayName("재고 단계 실패 : 두 번째 상품이 품절이면 먼저 차감한 상품의 재고도 복구된다.")
    void stockFailure() {

        State before = currentState();

        assertOrderFails(ErrorCode.OUT_OF_STOCK, null, item(skuId, 1), item(otherSkuId, 2));

        assertThat(currentState()).isEqualTo(before);
    }

    @Test
    @DisplayName("쿠폰 단계 실패 : 최소 주문 금액 미달이면 차감된 재고가 복구된다.")
    void couponFailure() {

        State before = currentState();

        assertOrderFails(ErrorCode.COUPON_NOT_APPLICABLE, userCouponId, item(skuId, 1));

        assertThat(currentState()).isEqualTo(before);
    }

    @Test
    @DisplayName("포인트 단계 실패 : 잔액이 부족하면 재고와 쿠폰이 복구된다.")
    void pointFailure() {

        State before = currentState();

        assertOrderFails(ErrorCode.INSUFFICIENT_POINT, userCouponId, item(skuId, 4));

        assertThat(currentState()).isEqualTo(before);
    }

    @Test
    @DisplayName("포인트까지 차감한 뒤 예상 못 한 오류가 나도 재고, 쿠폰, 포인트가 모두 복구된다.")
    void failureAfterPoint() {

        doAnswer(invocation -> {
            invocation.callRealMethod();
            throw new IllegalStateException("포인트 차감 직후 오류");
        }).when(pointService).use(anyLong(), anyInt(), anyLong());

        State before = currentState();

        assertThatThrownBy(() -> orderFacade.create(userId, request(newKey(), userCouponId, item(skuId, 2))))
            .isInstanceOf(IllegalStateException.class);

        assertThat(currentState()).isEqualTo(before);
    }

    @Test
    @DisplayName("같은 주문 요청 키로 두 번 주문 → DUPLICATE_ORDER, 첫 주문만 반영된다.")
    void duplicateOrderKey() {

        String orderKey = newKey();
        orderFacade.create(userId, request(orderKey, null, item(skuId, 1)));
        State afterFirst = currentState();

        assertThatThrownBy(() -> orderFacade.create(userId, request(orderKey, null, item(skuId, 1))))
            .isInstanceOfSatisfying(BusinessException.class,
                e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.DUPLICATE_ORDER));

        assertThat(currentState()).isEqualTo(afterFirst);
        assertThat(afterFirst.orders()).isEqualTo(1);
        assertThat(afterFirst.stock()).isEqualTo(9 + 1);
        assertThat(afterFirst.balance()).isEqualTo(20000);
    }

    private int count(String sql, Long id) {
        return jdbcTemplate.queryForObject(sql, Integer.class, id);
    }

    private void assertOrderFails(ErrorCode expected, Long userCouponId, OrderCreateRequest.Item... items) {
        assertThatThrownBy(() -> orderFacade.create(userId, request(newKey(), userCouponId, items)))
            .isInstanceOfSatisfying(BusinessException.class,
                e -> assertThat(e.getErrorCode()).isEqualTo(expected));
    }

    private OrderCreateRequest request(String orderKey, Long userCouponId, OrderCreateRequest.Item... items) {
        return new OrderCreateRequest(orderKey, List.of(items), userCouponId, "김르탄", "010-1234-5678", "서울시 강남구");
    }

    private OrderCreateRequest.Item item(Long skuId, int quantity) {
        return new OrderCreateRequest.Item(skuId, quantity);
    }

    private String newKey() {
        return UUID.randomUUID().toString();
    }
}
