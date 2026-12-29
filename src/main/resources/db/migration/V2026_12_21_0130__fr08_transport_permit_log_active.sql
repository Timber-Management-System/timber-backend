-- FR-08 Transport permit: keep transport_permit_logs rows instead of deleting them when editing a draft or pending permit (BR-09).
-- timber_app has SELECT, INSERT and UPDATE only (no DELETE, V2026_12_14_0980__grants.sql).
ALTER TABLE licence.transport_permit_logs
    ADD COLUMN IF NOT EXISTS active boolean NOT NULL DEFAULT true;

COMMENT ON COLUMN licence.transport_permit_logs.active IS 'FR-08 false when a log was removed while editing a draft or pending permit (BR-09)';

CREATE INDEX IF NOT EXISTS ix_transport_permit_logs_active
    ON licence.transport_permit_logs (transport_permit_id, log_id)
    WHERE active = true;
