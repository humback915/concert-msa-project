CREATE DATABASE IF NOT EXISTS payment_db;
USE payment_db;

CREATE TABLE IF NOT EXISTS payments (
    id               BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    order_id         BIGINT       NOT NULL,
    payment_key      VARCHAR(255),
    total_amount     BIGINT       NOT NULL,
    refunded_amount  BIGINT       NOT NULL DEFAULT 0,
    method           VARCHAR(50),
    idempotency_key  VARCHAR(255) NOT NULL UNIQUE,
    status           VARCHAR(30)  NOT NULL,
    created_date     DATETIME(6)  NOT NULL,
    updated_date     DATETIME(6)  NOT NULL,
    INDEX idx_payments_order_id (order_id)
);

CREATE TABLE IF NOT EXISTS payment_refunds (
    id              BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    payment_id      BIGINT       NOT NULL,
    order_item_id   BIGINT,
    type            VARCHAR(20)  NOT NULL,
    refund_amount   BIGINT       NOT NULL,
    reason          VARCHAR(500),
    status          VARCHAR(20)  NOT NULL,
    requested_date  DATETIME(6)  NOT NULL,
    processed_date  DATETIME(6),
    created_date    DATETIME(6)  NOT NULL,
    updated_date    DATETIME(6)  NOT NULL,
    CONSTRAINT fk_payment_refunds_payment FOREIGN KEY (payment_id) REFERENCES payments(id),
    INDEX idx_payment_refunds_payment_id (payment_id)
);
