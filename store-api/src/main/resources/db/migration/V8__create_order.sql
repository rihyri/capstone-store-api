CREATE TABLE orders
(
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    user_id         BIGINT       NOT NULL,
    order_key       VARCHAR(64)  NOT NULL,
    status          VARCHAR(30)  NOT NULL,
    total_amount    INT          NOT NULL,
    discount_amount INT          NOT NULL DEFAULT 0,
    paid_point      INT          NOT NULL,
    refunded_amount INT          NOT NULL DEFAULT 0,
    user_coupon_id  BIGINT       NULL,
    receiver_name   VARCHAR(20)  NOT NULL,
    receiver_phone  VARCHAR(13)  NOT NULL,
    address         VARCHAR(255) NOT NULL,
    ordered_at      DATETIME(6)  NOT NULL,
    created_at      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_orders_key (user_id, order_key),
    INDEX idx_orders_user_ordered (user_id, ordered_at),
    CONSTRAINT ck_orders_discount CHECK (discount_amount >= 0 AND discount_amount <= total_amount),
    CONSTRAINT ck_orders_paid CHECK (paid_point = total_amount - discount_amount),
    CONSTRAINT ck_orders_refunded CHECK (refunded_amount >= 0 AND refunded_amount <= paid_point)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE order_item
(
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    order_id     BIGINT       NOT NULL,
    product_id   BIGINT       NOT NULL,
    sku_id       BIGINT       NOT NULL,
    product_name VARCHAR(100) NOT NULL,
    option_key   VARCHAR(255) NOT NULL,
    unit_price   INT          NOT NULL,
    quantity     INT          NOT NULL,
    created_at   DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at   DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    INDEX idx_order_item_order (order_id),
    CONSTRAINT ck_order_item_quantity CHECK (quantity > 0),
    CONSTRAINT fk_order_item_order FOREIGN KEY (order_id) REFERENCES orders (id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE order_status_history
(
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    order_id    BIGINT       NOT NULL,
    from_status VARCHAR(30)  NULL,
    to_status   VARCHAR(30)  NOT NULL,
    changed_by  BIGINT       NULL,
    reason      VARCHAR(255) NULL,
    created_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    INDEX idx_order_history_order (order_id),
    CONSTRAINT fk_order_history_order FOREIGN KEY (order_id) REFERENCES orders (id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;