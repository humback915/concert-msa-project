CREATE DATABASE IF NOT EXISTS order_db;
USE order_db;

CREATE TABLE IF NOT EXISTS reservations (
    id            BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id       BIGINT       NOT NULL,
    schedule_id   BIGINT       NOT NULL,
    status        VARCHAR(20)  NOT NULL,
    expired_date  DATETIME(6)  NOT NULL,
    created_date  DATETIME(6)  NOT NULL,
    updated_date  DATETIME(6)  NOT NULL,
    INDEX idx_reservations_user_id (user_id),
    INDEX idx_reservations_expired_date (expired_date)
);

CREATE TABLE IF NOT EXISTS reservation_seats (
    id              BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    reservation_id  BIGINT       NOT NULL,
    seat_id         BIGINT       NOT NULL,
    price           BIGINT       NOT NULL,
    created_date    DATETIME(6)  NOT NULL,
    updated_date    DATETIME(6)  NOT NULL,
    CONSTRAINT fk_reservation_seats_reservation FOREIGN KEY (reservation_id) REFERENCES reservations(id)
);

CREATE TABLE IF NOT EXISTS orders (
    id              BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id         BIGINT       NOT NULL,
    reservation_id  BIGINT       NOT NULL,
    total_amount    BIGINT       NOT NULL,
    status          VARCHAR(30)  NOT NULL,
    discount_amount BIGINT       NULL,
    coupon_user_id  BIGINT       NULL,
    created_date    DATETIME(6)  NOT NULL,
    updated_date    DATETIME(6)  NOT NULL,
    CONSTRAINT fk_orders_reservation FOREIGN KEY (reservation_id) REFERENCES reservations(id),
    INDEX idx_orders_user_id_created_date (user_id, created_date)
);

CREATE TABLE IF NOT EXISTS order_items (
    id            BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    order_id      BIGINT       NOT NULL,
    seat_id       BIGINT       NOT NULL,
    price         BIGINT       NOT NULL,
    status        VARCHAR(30)  NOT NULL,
    created_date  DATETIME(6)  NOT NULL,
    CONSTRAINT fk_order_items_order FOREIGN KEY (order_id) REFERENCES orders(id)
);

CREATE TABLE IF NOT EXISTS coupons (
    id                   BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    coupon_name          VARCHAR(100) NOT NULL,
    coupon_type          VARCHAR(30)  NOT NULL,
    discount_value       BIGINT       NOT NULL,
    min_order_amount     BIGINT       NOT NULL,
    max_discount_amount  BIGINT       NOT NULL,
    start_date           DATETIME(6)  NOT NULL,
    end_date             DATETIME(6)  NOT NULL,
    usage_limit          INT          NOT NULL,
    issued_count         INT          NOT NULL,
    is_active            TINYINT(1)   NOT NULL,
    created_date         DATETIME(6)  NOT NULL,
    updated_date         DATETIME(6)  NOT NULL
);

CREATE TABLE IF NOT EXISTS coupon_users (
    id           BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    coupon_id    BIGINT       NOT NULL,
    user_id      BIGINT       NOT NULL,
    code         VARCHAR(36)  NOT NULL,
    status       VARCHAR(30)  NOT NULL,
    created_date DATETIME(6)  NOT NULL,
    updated_date DATETIME(6)  NOT NULL,
    CONSTRAINT fk_coupon_users_coupon FOREIGN KEY (coupon_id) REFERENCES coupons(id),
    UNIQUE KEY uk_coupon_users_code (code),
    INDEX idx_coupon_users_coupon_id_user_id (coupon_id, user_id)
);
