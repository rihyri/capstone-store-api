CREATE TABLE point_charge
(
    id             BIGINT      NOT NULL AUTO_INCREMENT,
    user_id        BIGINT      NOT NULL,
    amount         INT         NOT NULL,
    depositor_name VARCHAR(20) NOT NULL,
    status         VARCHAR(20) NOT NULL DEFAULT 'REQUESTED',
    approved_by    BIGINT      NULL,
    approved_at    DATETIME(6) NULL,
    ledger_id      BIGINT      NULL,
    created_at     DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at     DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    INDEX idx_charge_user (user_id, created_at),
    INDEX idx_charge_status (status, created_at),
    CONSTRAINT ck_charge_amount CHECK (amount > 0),
    CONSTRAINT fk_charge_ledger FOREIGN KEY (ledger_id) REFERENCES point_ledger (id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;