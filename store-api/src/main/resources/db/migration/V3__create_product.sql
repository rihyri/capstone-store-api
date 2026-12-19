CREATE TABLE product
(
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    name        VARCHAR(100) NOT NULL,
    price       INT          NOT NULL,
    category    VARCHAR(50)  NOT NULL,
    description TEXT         NOT NULL,
    image_url   VARCHAR(500) NOT NULL,
    tags        JSON         NOT NULL,
    option_json JSON         NULL,
    status      VARCHAR(20)  NOT NULL DEFAULT 'ON_SALE',
    sales_count INT          NOT NULL DEFAULT 0,
    created_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT ck_product_price CHECK (price >= 0),
    INDEX idx_product_status_created (status, created_at),
    INDEX idx_product_category_status (category, status)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE sku
(
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    product_id    BIGINT       NOT NULL,
    sku_code      VARCHAR(30)  NOT NULL,
    option_key    VARCHAR(255) NOT NULL,
    option_values JSON         NOT NULL,
    stock         INT          NOT NULL,
    is_active     TINYINT(1)   NOT NULL DEFAULT 1,
    created_at    DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at    DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uk_sku_code UNIQUE (sku_code),
    CONSTRAINT uk_sku_product_option UNIQUE (product_id, option_key),
    CONSTRAINT ck_sku_stock CHECK (stock >= 0),
    CONSTRAINT fk_sku_product FOREIGN KEY (product_id) REFERENCES product (id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE product_history
(
    id           BIGINT      NOT NULL AUTO_INCREMENT,
    product_id   BIGINT      NOT NULL,
    sku_id       BIGINT      NULL,
    type         VARCHAR(20) NOT NULL,
    reason       VARCHAR(20) NOT NULL,
    before_value INT         NOT NULL,
    after_value  INT         NOT NULL,
    changed_by   BIGINT      NULL,
    created_at   DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at   DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    INDEX idx_history_product (product_id, created_at),
    INDEX idx_history_sku (sku_id, created_at),
    CONSTRAINT fk_history_product FOREIGN KEY (product_id) REFERENCES product (id),
    CONSTRAINT fk_history_sku FOREIGN KEY (sku_id) REFERENCES sku (id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;