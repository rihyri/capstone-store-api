CREATE TABLE point_balance
(
    user_id    BIGINT      NOT NULL,
    balance    INT         NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (user_id),
    CONSTRAINT ck_point_balance CHECK (balance >= 0)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE point_ledger
(
    id               BIGINT      NOT NULL AUTO_INCREMENT,
    user_id          BIGINT      NOT NULL,
    point_type       VARCHAR(20) NOT NULL,
    type             VARCHAR(20) NOT NULL,
    amount           INT         NOT NULL,
    balance_after    INT         NOT NULL,
    remaining_amount INT         NULL,
    source_ledger_id BIGINT      NULL,
    order_id         BIGINT      NULL,
    expires_at       DATETIME(6) NULL,
    created_at       DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at       DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    INDEX idx_ledger_user_created (user_id, created_at),
    INDEX idx_ledger_user_expires (user_id, expires_at),
    INDEX idx_ledger_order (order_id),
    CONSTRAINT ck_ledger_remaining CHECK (remaining_amount IS NULL OR remaining_amount >= 0),
    CONSTRAINT fk_ledger_source FOREIGN KEY (source_ledger_id) REFERENCES point_ledger (id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;