-- FR-24: one receipt per delivery trip, and auditable removal of an open receipt line.
-- A voided line is retained (BR-09); only non-voided lines reserve their log ID.

ALTER TABLE sawmill.log_receipt_lines
    ADD COLUMN voided boolean NOT NULL DEFAULT false,
    ADD COLUMN void_reason text,
    ADD CONSTRAINT ck_log_receipt_lines_void_reason CHECK (
        (voided OR void_reason IS NULL)
        AND (void_reason IS NULL OR length(btrim(void_reason)) > 0)
    ),
    ADD CONSTRAINT fk_log_receipt_lines_log_id FOREIGN KEY (log_id) REFERENCES felling.logs (id);

ALTER TABLE sawmill.log_receipt_lines
    DROP CONSTRAINT uq_log_receipt_lines_log_id;

CREATE UNIQUE INDEX uq_log_receipt_lines_active_log_id
    ON sawmill.log_receipt_lines (log_id)
    WHERE NOT voided;

CREATE UNIQUE INDEX uq_log_receipts_trip_id
    ON sawmill.log_receipts (trip_id)
    WHERE trip_id IS NOT NULL;
