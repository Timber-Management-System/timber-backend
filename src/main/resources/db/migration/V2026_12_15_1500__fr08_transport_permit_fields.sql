-- FR-08 Transport permit: the fields of the record screen, trips, approval (BR-07) and one row per log (BR-03, BR-04).
ALTER TABLE licence.transport_permits
    ADD COLUMN IF NOT EXISTS vehicle_and_route text,
    ADD COLUMN IF NOT EXISTS driver_name       text,
    ADD COLUMN IF NOT EXISTS scheduled_trips   integer NOT NULL DEFAULT 1,
    ADD COLUMN IF NOT EXISTS completed_trips   integer NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS document_name     text,
    ADD COLUMN IF NOT EXISTS approved_by       bigint,
    ADD COLUMN IF NOT EXISTS approved_at       timestamptz;

ALTER TABLE licence.transport_permits
    ADD CONSTRAINT ck_transport_permits_trips        CHECK (scheduled_trips >= 1 AND completed_trips >= 0 AND completed_trips <= scheduled_trips),
    ADD CONSTRAINT ck_transport_permits_volume       CHECK (volume_m3 IS NULL OR volume_m3 >= 0),
    ADD CONSTRAINT ck_transport_permits_dates        CHECK (valid_from IS NULL OR valid_to IS NULL OR valid_to >= valid_from),
    -- BR-07 maker-checker: the person who recorded the permit cannot approve it.
    ADD CONSTRAINT ck_transport_permits_maker_checker CHECK (approved_by IS NULL OR created_by IS NULL OR approved_by <> created_by),
    ADD CONSTRAINT fk_transport_permits_approved_by  FOREIGN KEY (approved_by) REFERENCES auth.users (id);

-- A log is listed once per permit.
CREATE UNIQUE INDEX IF NOT EXISTS uq_transport_permit_logs_permit_log ON licence.transport_permit_logs (transport_permit_id, log_id);
CREATE INDEX IF NOT EXISTS ix_transport_permits_valid_to ON licence.transport_permits (valid_to);
