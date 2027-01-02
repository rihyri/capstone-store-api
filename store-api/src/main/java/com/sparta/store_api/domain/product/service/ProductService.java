package com.sparta.store_api.domain.product.service;

import com.sparta.store_api.domain.product.dto.request.ProductCreateRequest;
import com.sparta.store_api.domain.product.dto.request.ProductSort;
import com.sparta.store_api.domain.product.dto.request.SkuQuantity;
import com.sparta.store_api.domain.product.dto.response.SoldItem;
import com.sparta.store_api.domain.product.dto.response.ProductAdminResponse;
import com.sparta.store_api.domain.product.dto.response.ProductDetailResponse;
import com.sparta.store_api.domain.product.dto.response.ProductSummaryResponse;
import com.sparta.store_api.domain.product.entity.ChangeReason;
import com.sparta.store_api.domain.product.entity.Product;
import com.sparta.store_api.domain.product.entity.ProductHistory;
import com.sparta.store_api.domain.product.entity.ProductStatus;
import com.sparta.store_api.domain.product.entity.Sku;
import com.sparta.store_api.domain.product.option.OptionCombination;
import com.sparta.store_api.domain.product.option.OptionParser;
import com.sparta.store_api.domain.product.repository.ProductHistoryRepository;
import com.sparta.store_api.domain.product.repository.ProductRepository;
import com.sparta.store_api.domain.product.repository.SkuRepository;
import com.sparta.store_api.global.exception.BusinessException;
import com.sparta.store_api.global.exception.ErrorCode;
import com.sparta.store_api.global.response.PageResponse;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductService {

    private final ProductRepository productRepository;
    private final SkuRepository skuRepository;
    private final ProductHistoryRepository historyRepository;

    private static final int PAGE_SIZE = 20;

    @Transactional
    public ProductAdminResponse register(Long adminId, ProductCreateRequest request) {

        // 1. 저장 전에 옵션부터 검증 (형식이 틀리면 저장 X)
        List<OptionCombination> combinations = OptionParser.parse(request.options(), request.stock());

        // 2. 상품 저장
        Product product = productRepository.save(Product.create(
            request.name(),
            request.price(),
            request.category(),
            request.description(),
            request.imageUrl(),
            request.tags(),
            emptyToNull(request.options())
        ));

        // 3. 조합마다 SKU 생성 + 초기 재고 이력 (0 → n)
        for (OptionCombination combination : combinations) {
            createSku(adminId, product, combination);
        }

        return ProductAdminResponse.from(product);
    }

    @Transactional
    public ProductAdminResponse update(Long adminId, Long productId, ProductCreateRequest request) {

        // 1. 등록과 같이 옵션부터 검증
        List<OptionCombination> combinations = OptionParser.parse(request.options(), request.stock());

        Product product = productRepository.findById(productId)
            .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND_PRODUCT));

        // 2. 가격: 바뀐 경우에만 PRICE 이력
        int newPrice = request.price();

        if (product.getPrice() != newPrice) {
            int beforePrice = product.changePrice(newPrice);
            historyRepository.save(ProductHistory.price(productId, beforePrice, newPrice, adminId));
        }

        // 3. 가격 외 기본 정보 (이력 대상 X)
        product.updateInfo(
            request.name(),
            request.category(),
            request.description(),
            request.imageUrl(),
            request.tags(),
            emptyToNull(request.options())
        );

        // 4. SKU 동기화
        syncSkus(adminId, product, combinations);

        return ProductAdminResponse.from(product);
    }

    /*
     *  option_key로 기존 SKU와 새 조합을 비교
     *  없어짐 → 비활성 / 비활성인데 다시 들어옴 → 재활성
     */
    private void syncSkus(Long adminId, Product product, List<OptionCombination> combinations) {

        Map<String, Sku> existing = product.getSkus().stream()
            .collect(Collectors.toMap(Sku::getOptionKey, Function.identity()));

        Set<String> requestedKeys = new HashSet<>();

        for (OptionCombination combination : combinations) {
            requestedKeys.add(combination.optionKey());
            Sku sku = existing.get(combination.optionKey());

            if (sku == null) {
                createSku(adminId, product, combination);
                continue;
            }

            if (!sku.isActive()) {
                sku.activate();
            }

            int beforeStock = sku.changeStock(combination.stock());

            if (beforeStock != combination.stock()) {
                recordStock(adminId, sku, beforeStock, combination.stock());
            }
        }

        // 새 조합에 없는 활성 SKU → 비활성
        for (Sku sku : existing.values()) {
            if (sku.isActive() && !requestedKeys.contains(sku.getOptionKey())) {
                sku.deactivate();
            }
        }
    }

    private void createSku(Long adminId, Product product, OptionCombination combination) {
        Sku sku = skuRepository.save(Sku.create(
            product, combination.optionKey(), combination.optionValues(), combination.stock()
        ));

        recordStock(adminId, sku, 0, combination.stock());
    }

    private void recordStock(Long adminId, Sku sku, int before, int after) {
        historyRepository.save(ProductHistory.stock(
            sku.getProduct().getId(), sku.getId(), ChangeReason.ADMIN_UPDATE, before, after, adminId
        ));
    }

    private Map<String, Object> emptyToNull(Map<String, Object> options) {
        return (options == null || options.isEmpty()) ? null : options;
    }

    /*
     *  상품 목록: 판매 종료 제외, 카테고리는 선택
     */
    public PageResponse<ProductSummaryResponse> getProducts(String category, ProductSort sort, int page) {

        Pageable pageable = PageRequest.of(page, PAGE_SIZE, sort.getSort());

        Page<Product> products = (category == null || category.isBlank())
            ? productRepository.findByStatusNot(ProductStatus.DISCONTINUED, pageable)
            : productRepository.findByCategoryAndStatusNot(category, ProductStatus.DISCONTINUED, pageable);

        return PageResponse.from(products.map(ProductSummaryResponse::from));
    }

    /*
     *  상품 상세: 판매 종료도 조회 가능, 없는 id만 404
     */
    public ProductDetailResponse getProduct(Long productId) {
        Product product = productRepository.findById(productId)
            .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND_PRODUCT));
        return ProductDetailResponse.from(product);
    }

    /*
     *  주문 재고 차감 : SKU 잠금 → 구매 가능, 재고 확인 → 차감 → 판매량 증가 → ORDER 이력
     *  하나라도 실패하면 예외 → 호출한 주문 트랜잭션 전체가 롤백된다.
     */
    @Transactional
    public List<SoldItem> deductStock(Long userId, List<SkuQuantity> items) {

        // 같은 SKU 가 여러 번 오면 수량을 합친다.
        Map<Long, Integer> quantities = items.stream()
            .collect(Collectors.toMap(SkuQuantity::skuId, SkuQuantity::quantity, Math::addExact));

        List<Sku> skus = skuRepository.findAllByIdForUpdate(quantities.keySet());

        if (skus.size() != quantities.size()) {
            throw new BusinessException(ErrorCode.NOT_FOUND_SKU);
        }

        List<SoldItem> soldItems = new ArrayList<>();
        List<ProductHistory> histories = new ArrayList<>();

        for (Sku sku : skus) {
            int quantity = quantities.get(sku.getId());
            int before = sku.decreaseStock(quantity);
            soldItems.add(SoldItem.of(sku, quantity));
            historyRepository.save(ProductHistory.stock(
                sku.getProduct().getId(), sku.getId(), ChangeReason.ORDER, before, sku.getStock(), userId
            ));
        }

        // 이력보다 판매량이 먼저 : 이력 INSERT는 FK 때문에 상품 행에 공유 락을 걸어,
        // 순서가 반대면 같은 상품의 다른 옵션을 동시에 주문할 때 데드락이 난다.
        increaseSalesCount(soldItems);
        historyRepository.saveAll(histories);

        return soldItems;
    }

    // 상품별로 합쳐 id 순으로 갱신
    private void increaseSalesCount(List<SoldItem> soldItems) {
        Map<Long, Integer> quantityByProduct = soldItems.stream()
            .collect(Collectors.toMap(SoldItem::productId, SoldItem::quantity, Math::addExact, TreeMap::new));
        quantityByProduct.forEach(productRepository::increaseSalesCount);
    }

    public void validateExists(Long productId) {
        if (!productRepository.existsById(productId)) {
            throw new BusinessException(ErrorCode.NOT_FOUND_PRODUCT);
        }
    }
}
