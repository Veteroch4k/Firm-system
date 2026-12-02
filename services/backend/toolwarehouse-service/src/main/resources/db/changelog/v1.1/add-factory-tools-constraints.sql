--liquibase formatted sql

--changeset Veteroch4k:add-factory-tools-constraints
ALTER TABLE factory_tools
    ADD CONSTRAINT uq_factory_tools_factory_tooltype UNIQUE (factory_id, tooltype_id);

CREATE INDEX idx_factory_tools_factory_id ON factory_tools (factory_id);

--rollback DROP INDEX idx_factory_tools_factory_id; ALTER TABLE factory_tools DROP CONSTRAINT uq_factory_tools_factory_tooltype;
