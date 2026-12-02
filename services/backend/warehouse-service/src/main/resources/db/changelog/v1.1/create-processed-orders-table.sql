--liquibase formatted sql

--changeset Veteroch4k:create-processed-orders-table

CREATE TABLE processed_orders (
    order_id BIGINT PRIMARY KEY,
    processed_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

--rollback DROP TABLE processed_orders;