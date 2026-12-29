-- FR-07 Expiry alerts: what the alert screen shows, and the acknowledgement.
-- threshold_days is 30, 14 or 7 days before expiry, or -1 for the one-time "expired" alert.
-- One alert per document, per expiry date, per band (existing unique constraint), so the job is safe to re-run.
ALTER TABLE licence.expiry_alerts
    ADD COLUMN IF NOT EXISTS document_ref        text,
    ADD COLUMN IF NOT EXISTS holder              text,
    ADD COLUMN IF NOT EXISTS days_remaining      integer,
    ADD COLUMN IF NOT EXISTS notification_status text NOT NULL DEFAULT 'PENDING',
    ADD COLUMN IF NOT EXISTS acknowledged_at     timestamptz;

ALTER TABLE licence.expiry_alerts
    ADD CONSTRAINT ck_expiry_alerts_document_kind CHECK (document_kind IN ('COMPANY_LICENCE', 'FELLING_PERMIT', 'TRANSPORT_PERMIT')),
    ADD CONSTRAINT ck_expiry_alerts_threshold     CHECK (threshold_days IN (30, 14, 7, -1)),
    ADD CONSTRAINT ck_expiry_alerts_notification  CHECK (notification_status IN ('SENT', 'PENDING', 'FAILED')),
    ADD CONSTRAINT ck_expiry_alerts_acknowledged  CHECK ((acknowledged_at IS NULL) = (acknowledged_by IS NULL)),
    ADD CONSTRAINT fk_expiry_alerts_acknowledged_by FOREIGN KEY (acknowledged_by) REFERENCES auth.users (id);

CREATE INDEX IF NOT EXISTS ix_expiry_alerts_created_at ON licence.expiry_alerts (created_at DESC);
