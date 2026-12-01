--liquibase formatted sql

--changeset Veteroch4k:create-factory-orders-table

CREATE TABLE factory_orders (
    order_id BIGINT PRIMARY KEY,
    product_id BIGINT NOT NULL,
    product_quantity BIGINT NOT NULL,
    status VARCHAR(50) NOT NULL,
    materials_reserved BOOLEAN NOT NULL DEFAULT FALSE,
    tools_reserved BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

--rollback DROP TABLE factory_orders;
