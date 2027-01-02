package com.sparta.store_api.domain.order.service;

import com.sparta.store_api.domain.coupon.dto.request.DiscountItem;
import com.sparta.store_api.domain.coupon.service.UserCouponService;
import com.sparta.store_api.domain.order.dto.request.OrderCreateRequest;
import com.sparta.store_api.domain.order.dto.response.OrderResponse;
import com.sparta.store_api.domain.order.entity.Order;
import com.sparta.store_api.domain.order.entity.OrderItem;
import com.sparta.store_api.domain.order.repository.OrderRepository;
import com.sparta.store_api.domain.point.service.PointService;
import com.sparta.store_api.domain.product.dto.request.SkuQuantity;
import com.sparta.store_api.domain.product.dto.response.SoldItem;
import com.sparta.store_api.domain.product.service.ProductService;
import com.sparta.store_api.global.exception.BusinessException;
import com.sparta.store_api.global.exception.ErrorCode;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// 상품, 쿠폰, 포인트를 함께 바꾸는 주문 흐름의 순서를 맡ㅌ는다.
@Service
@RequiredArgsConstructor
public class OrderFacade {

    private final OrderRepository orderRepository;
    private final ProductService productService;
    private final UserCouponService userCouponService;
    private final PointService pointService;

    /*
     *  재고 차감 → 주문 접수 → 쿠폰 사용 → 포인트 차감 → 확장
     *  전체가 한 트랜잭션 : 어느 단계에서 예외가 나도 앞 단계가 모두 롤백된다.
     */
    @Transactional
    public OrderResponse create(Long userId, OrderCreateRequest request) {

        // 1. 재고 차감 : 가격은 DB의 현재 판매가를 쓴다.
        List<SoldItem> soldItems = productService.deductStock(userId, request.items().stream()
            .map(item -> new SkuQuantity(item.skuId(), item.quantity()))
            .toList());

        // 2. 주문 접수 : 쿠폰과 포인트에 주문 ID를 남겨야 하므로 먼저 저장한다.
        Order order = place(userId, request, soldItems);

        // 3. 쿠폰 사용
        if (request.userCouponId() != null) {
            int discount = userCouponService.use(
                userId, request.userCouponId(), order.getId(), toDiscountItems(soldItems)
            );
            order.applyCoupon(request.userCouponId(), discount);
        }

        // 4. 포인트 차감 : 쿠폰으로 0원이 되면 쓸 포인트가 없다.
        if (order.getPaidPoint() > 0) {
            pointService.use(userId, order.getPaidPoint(), order.getId());
        }

        // 5. 확정
        order.completePayment();

        return OrderResponse.from(order);
    }

    // 같은 주문 요청 키가 이미 있으면 UNIQUE 제약에 걸린다.
    private Order place(Long userId, OrderCreateRequest request, List<SoldItem> soldItems) {

        List<OrderItem> items = soldItems.stream()
            .map(sold -> OrderItem.create(
                sold.productId(), sold.skuId(), sold.productName(), sold.optionKey(),
                sold.unitPrice(), sold.quantity()))
            .toList();

        Order order = Order.place(userId, request.orderKey(), request.receiverName(),
            request.receiverPhone(), request.address(), items);

        try {
            return orderRepository.saveAndFlush(order);
        } catch (DataIntegrityViolationException e) {
            throw new BusinessException(ErrorCode.DUPLICATE_ORDER);
        }
    }

    private List<DiscountItem> toDiscountItems(List<SoldItem> soldItems) {
        return soldItems.stream()
            .map(sold -> new DiscountItem(sold.productId(), sold.category(), sold.amount()))
            .toList();
    }
}
