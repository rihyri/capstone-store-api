package com.sparta.store_api.domain.order.entity;

import static org.junit.jupiter.api.Assertions.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import com.sparta.store_api.domain.order.entity.Order;
import com.sparta.store_api.domain.order.entity.OrderItem;
import com.sparta.store_api.domain.order.entity.OrderStatus;
import com.sparta.store_api.domain.order.entity.OrderStatusHistory;
import java.util.List;
import org.assertj.core.groups.Tuple;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class OrderTest {

    @Test
    @DisplayName("접수 → 쿠폰 → 결제 완료 : 금액과 상태 이력이 맞게 바뀐다.")
    void placeToComplete() {

        Order order = order();
        assertThat(order.getTotalAmount()).isEqualTo(74800);
        assertThat(order.getPaidPoint()).isEqualTo(74800);

        order.applyCoupon(1L, 5000);
        order.completePayment();

        assertThat(order.getDiscountAmount()).isEqualTo(5000);
        assertThat(order.getPaidPoint()).isEqualTo(69800);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.PAYMENT_COMPLETED);
        assertThat(order.getHistories())
            .extracting(OrderStatusHistory::getFromStatus, OrderStatusHistory::getToStatus)
            .containsExactly(
                tuple(null, OrderStatus.ORDER_PLACED),
                tuple(OrderStatus.ORDER_PLACED, OrderStatus.PAYMENT_COMPLETED)
            );
    }

    @Test
    @DisplayName("쿠폰은 한 장만, 할인은 상품 합계를 넘을 수 없다.")
    void couponRules() {
        assertThatThrownBy(() -> order().applyCoupon(1L, 74801)).isInstanceOf(IllegalArgumentException.class);

        Order order = order();
        order.applyCoupon(1L, 1000);
        assertThatThrownBy(() -> order.applyCoupon(2L, 1000)).isInstanceOf(IllegalStateException.class);
    }

    private Order order() {
        return Order.place(1L, "key-1", "김르탄", "010-1234-5678", "서울시 강남구", List.of(
            OrderItem.create(1L, 11L, "마우스", "색상:네이비", 29900, 2),
            OrderItem.create(2L, 21L, "매트", "DEFAULT", 15000, 1)));
    }
}