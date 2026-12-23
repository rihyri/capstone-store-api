package com.sparta.store_api.domain.product.entity;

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
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.springframework.security.core.parameters.P;

@Entity
@Table(name = "product")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Product extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false)
    private int price;

    @Column(nullable = false, length = 50)
    private String category;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "image_url", nullable = false, length = 500)
    private String imageUrl;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    private List<String> tags = new ArrayList<>();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "option_json")
    private Map<String, Object> optionJson;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private ProductStatus status;

    @Column(name = "sales_count", nullable = false)
    private int salesCount;

    @OneToMany(mappedBy = "product", cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    @OrderBy("id ASC")
    private List<Sku> skus = new ArrayList<>();

    public static Product create (String name, int price, String category, String description,
                                  String imageUrl, List<String> tags, Map<String, Object> optionJson) {
        Product product = new Product();
        product.name = name;
        product.price = price;
        product.category = category;
        product.description = description;
        product.imageUrl = imageUrl;
        product.tags = new ArrayList<>(tags);
        product.optionJson = optionJson;
        product.status = ProductStatus.ON_SALE;
        product.salesCount = 0;
        return product;
    }

    // 가격 외 기본 정보 수정
    public void updateInfo(String name, String category, String description,
                           String imageUrl, List<String> tags, Map<String, Object> optionJson) {
        this.name = name;
        this.category = category;
        this.description = description;
        this.imageUrl = imageUrl;
        this.tags = new ArrayList<>(tags);
        this.optionJson = optionJson;
    }

    // 이력 기록용
    public int changePrice(int newPrice) {
        int before = this.price;
        this.price = newPrice;
        return before;
    }

    public void changeStatus(ProductStatus status) {
        this.status = status;
    }

    // SKU 코드 : P{productId}-{순번 3자리}. SKU는 지우지 않으므로 size + 1 이 곧 다음 순번이다.
    public String nextSkuCode() {

        if (this.id == null) {
            throw new IllegalStateException("상품을 먼저 저장해야 SKU 코드를 만들 수 있습니다.");
        }

        return "P%d-%03d".formatted(this.id, this.skus.size() + 1);
    }

    void addSku(Sku sku) {
        this.skus.add(sku);
    }

    public List<Sku> getActiveSkus() {
        return skus.stream().filter(Sku::isActive).toList();
    }

    public void increaseSalesCount(int quantity) {
        this.salesCount += quantity;
    }
}
