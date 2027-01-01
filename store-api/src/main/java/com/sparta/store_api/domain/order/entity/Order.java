package com.sparta.store_api.domain.order.entity;

import com.sparta.store_api.global.entity.BaseTimeEntity;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.springframework.data.jpa.repository.JpaRepository;

@Entity
@Table(name = "orders")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Order extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    // 주문 요청 키 : 같은 요청이 두 번 와도 주문은 하나 (ORD-04)
    @Column(name = "order_key", nullable = false, length = 64)
    private String orderKey;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 30)
    private OrderStatus status;

    @Column(name = "total_amount", nullable = false)
    private int totalAmount;

    @Column(name = "discount_amount", nullable = false)
    private int discountAmount;

    // 결제한 포인트 = 상품 합계 - 할인
    @Column(name = "paid_point", nullable = false)
    private int paidPoint;

    @Column(name = "refunded_amount", nullable = false)
    private int refundedAmount;

    @Column(name = "user_coupon_id")
    private Long userCouponId;

    @Column(name = "receiver_name", nullable = false, length = 20)
    private String receiverName;

    @Column(name = "receiver_phone", nullable = false, length = 13)
    private String receiverPhone;

    @Column(nullable = false)
    private String address;

    @Column(name = "ordered_at", nullable = false)
    private LocalDateTime orderedAt;

    @OneToMany(mappedBy = "order", cascade = CascadeType.PERSIST)
    @OrderBy("id ASC")
    private List<OrderItem> items = new ArrayList<>();

    @OneToMany(mappedBy = "order", cascade = CascadeType.PERSIST)
    @OrderBy("id ASC")
    private List<OrderStatusHistory> histories = new ArrayList<>();

    // 주문 접수 : 할인 전 금액으로 시작
    public static Order place(Long userId, String orderKey, String receiverName, String receiverPhone,
        String address, List<OrderItem> items) {

        if (items.isEmpty()) {
            throw new IllegalArgumentException("주문 상품이 없습니다.");
        }

        Order order = new Order();
        order.userId = userId;
        order.orderKey = orderKey;
        order.receiverName = receiverName;
        order.receiverPhone = receiverPhone;
        order.address = address;
        order.orderedAt = LocalDateTime.now();

        for (OrderItem item : items) {
            item.assignTo(order);
            order.items.add(item);
            order.totalAmount = Math.addExact(order.totalAmount, item.getAmount());
        }

        order.paidPoint = order.totalAmount;
        order.changeStatus(OrderStatus.ORDER_PLACED, userId, null);
        return order;
    }

    // 쿠폰 할인 반영
    public void applyCoupon(Long userCouponId, int discountAmount) {

        if (status != OrderStatus.ORDER_PLACED || this.userCouponId != null) {
            throw new IllegalStateException("쿠폰은 결제 전에 한 번만 적용할 수 있습니다.");
        }

        if (discountAmount < 0 || discountAmount > totalAmount) {
            throw new IllegalArgumentException("할인 금액이 올바르지 않습니다.");
        }

        this.userCouponId = userCouponId;
        this.discountAmount = discountAmount;
        this.paidPoint = totalAmount - discountAmount;
    }

    // 결제 완료 = 주문 확정
    public void completePayment() {

        if (status != OrderStatus.ORDER_PLACED) {
            throw new IllegalStateException("접수 상태의 주문만 결제를 완료할 수 있습니다.");
        }

        changeStatus(OrderStatus.PAYMENT_COMPLETED, userId, null);
    }

    private void changeStatus(OrderStatus to, Long changedBy, String reason) {
        histories.add(OrderStatusHistory.of(this, status, to, changedBy, reason));
        this.status = to;
    }
}