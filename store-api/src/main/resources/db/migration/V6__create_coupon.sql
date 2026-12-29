CREATE TABLE coupon
(
    id               BIGINT       NOT NULL AUTO_INCREMENT,
    name             VARCHAR(100) NOT NULL,
    type             VARCHAR(20)  NOT NULL,
    discount_value   INT          NOT NULL,
    max_discount     INT          NULL,
    min_order_amount INT          NOT NULL DEFAULT 0,
    expiration_type  VARCHAR(30)  NOT NULL,
    valid_days       INT          NULL,
    start_date       DATETIME(6)  NULL,
    end_date         DATETIME(6)  NULL,
    target_type      VARCHAR(20)  NOT NULL,
    target_value     VARCHAR(50)  NULL,
    total_quantity   INT          NULL,
    issued_quantity  INT          NOT NULL DEFAULT 0,
    status           VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
    created_at       DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at       DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT ck_coupon_discount CHECK (discount_value > 0),
    CONSTRAINT ck_coupon_min_order CHECK (min_order_amount >= 0),
    CONSTRAINT ck_coupon_issued CHECK (issued_quantity >= 0 AND (total_quantity IS NULL OR issued_quantity <= total_quantity))
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;