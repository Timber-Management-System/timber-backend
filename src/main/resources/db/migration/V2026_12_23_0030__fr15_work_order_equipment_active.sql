ALTER TABLE felling.work_order_equipment
    ADD COLUMN IF NOT EXISTS active boolean NOT NULL DEFAULT true;

COMMENT ON COLUMN felling.work_order_equipment.active IS 'FR-15 false when equipment is removed from a work order (BR-09)';

CREATE INDEX IF NOT EXISTS ix_work_order_equipment_active
    ON felling.work_order_equipment (work_order_id)
    WHERE active = true;