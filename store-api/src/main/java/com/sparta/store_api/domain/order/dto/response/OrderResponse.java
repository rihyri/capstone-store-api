package com.sparta.store_api.domain.order.dto.response;

import com.sparta.store_api.domain.order.entity.Order;
import com.sparta.store_api.domain.order.entity.OrderItem;
import com.sparta.store_api.domain.order.entity.OrderStatus;
import java.time.LocalDateTime;
import java.util.List;

public record OrderResponse(
    Long orderId,
    OrderStatus status,
    int totalAmount,
    int discountAmount,
    int paidPoint,
    Long userCouponId,
    List<ItemResponse> items,
    LocalDateTime orderedAt
) {

    public static OrderResponse from(Order order) {
        return new OrderResponse(
            order.getId(),
            order.getStatus(),
            order.getTotalAmount(),
            order.getDiscountAmount(),
            order.getPaidPoint(),
            order.getUserCouponId(),
            order.getItems().stream().map(ItemResponse::from).toList(),
            order.getOrderedAt()
        );
    }

    public record ItemResponse(
        Long productId,
        Long skuId,
        String productName,
        String optionKey,
        int unitPrice,
        int quantity,
        int amount
    ) {

        public static ItemResponse from(OrderItem item) {
            return new ItemResponse(
                item.getProductId(),
                item.getSkuId(),
                item.getProductName(),
                item.getOptionKey(),
                item.getUnitPrice(),
                item.getQuantity(),
                item.getAmount()
            );
        }
    }
}
