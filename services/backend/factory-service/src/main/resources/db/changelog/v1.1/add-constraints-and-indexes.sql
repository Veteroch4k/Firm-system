--liquibase formatted sql

--changeset Veteroch4k:add-constraints-and-indexes

CREATE INDEX idx_operations_factory_id ON operations(factory_id);
ALTER TABLE operation_tools ALTER COLUMN quantity SET NOT NULL;

--rollback ALTER TABLE operation_tools ALTER COLUMN quantity DROP NOT NULL;
--rollback DROP INDEX idx_operations_factory_id;
