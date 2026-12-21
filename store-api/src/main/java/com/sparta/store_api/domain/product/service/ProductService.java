package com.sparta.store_api.domain.product.service;

import com.sparta.store_api.domain.product.dto.request.ProductCreateRequest;
import com.sparta.store_api.domain.product.dto.response.ProductAdminResponse;
import com.sparta.store_api.domain.product.entity.ChangeReason;
import com.sparta.store_api.domain.product.entity.Product;
import com.sparta.store_api.domain.product.entity.ProductHistory;
import com.sparta.store_api.domain.product.entity.Sku;
import com.sparta.store_api.domain.product.option.OptionCombination;
import com.sparta.store_api.domain.product.option.OptionParser;
import com.sparta.store_api.domain.product.repository.ProductHistoryRepository;
import com.sparta.store_api.domain.product.repository.ProductRepository;
import com.sparta.store_api.domain.product.repository.SkuRepository;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductService {

    private final ProductRepository productRepository;
    private final SkuRepository skuRepository;
    private final ProductHistoryRepository historyRepository;

    @Transactional
    public ProductAdminResponse register(Long adminId, ProductCreateRequest request) {

        // 1. 저장 전에 옵션부터 검증 → 형식이 틀리면 저장되지 않음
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

        // 3. 조합마다 SKU 생성 + 초기화 재고 이력
        for (OptionCombination combination : combinations) {
            Sku sku = skuRepository.save(Sku.create(
                product, combination.optionKey(), combination.optionValues(), combination.stock()
            ));
            historyRepository.save(ProductHistory.stock(
                product.getId(), sku.getId(), ChangeReason.ADMIN_UPDATE, 0, combination.stock(), adminId
            ));
        }

        return ProductAdminResponse.from(product);
    }

    private Map<String, Object> emptyToNull (Map<String, Object> options) {
        return (options == null || options.isEmpty()) ? null : options;
    }
}
