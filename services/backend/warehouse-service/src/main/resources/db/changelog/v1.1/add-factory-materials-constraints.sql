--liquibase formatted sql

--changeset Veteroch4k:add-factory-materials-constraints
ALTER TABLE factory_materials
    ADD CONSTRAINT uq_factory_materials_factory_material UNIQUE (factory_id, material_id);

CREATE INDEX idx_factory_materials_factory_id ON factory_materials (factory_id);

--rollback DROP INDEX idx_factory_materials_factory_id; ALTER TABLE factory_materials DROP CONSTRAINT uq_factory_materials_factory_material;
