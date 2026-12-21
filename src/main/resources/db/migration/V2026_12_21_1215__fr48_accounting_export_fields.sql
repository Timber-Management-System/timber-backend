-- FR-48 Accounting export: additive fields for connection settings, BR-09 account mapping lifecycle,
-- overlap detection, immutable mapping snapshots, exception-based BR-07 sign-off, and CSV/JSON export storage.
-- Constraints touching pre-existing columns use NOT VALID so legacy dev rows do not block migration;
-- every new or updated row is checked.

-- 1. finance.accounting_config
ALTER TABLE finance.accounting_config
    ADD COLUMN IF NOT EXISTS accounting_system text NOT NULL DEFAULT 'CSV_FILE',
    ADD COLUMN IF NOT EXISTS export_mode       text NOT NULL DEFAULT 'FILE_EXPORT',
    ADD COLUMN IF NOT EXISTS scopes            text NOT NULL DEFAULT '["invoices","payments","supplierBills","costJournals"]',
    ADD COLUMN IF NOT EXISTS period_start      date,
    ADD COLUMN IF NOT EXISTS period_end        date,
    ADD COLUMN IF NOT EXISTS schedule          text NOT NULL DEFAULT 'MANUAL';

ALTER TABLE finance.accounting_config
    ADD CONSTRAINT ck_accounting_config_system
        CHECK (accounting_system IN ('QUICKBOOKS', 'XERO', 'CSV_FILE')),
    ADD CONSTRAINT ck_accounting_config_mode
        CHECK (export_mode IN ('FILE_EXPORT', 'API_SYNC')),
    ADD CONSTRAINT ck_accounting_config_schedule
        CHECK (schedule IN ('MANUAL', 'DAILY_2300', 'WEEKLY_SUN_2300', 'MONTHLY_END')),
    ADD CONSTRAINT ck_accounting_config_period_close_day
        CHECK (period_close_day IS NULL OR period_close_day BETWEEN 1 AND 31) NOT VALID,
    ADD CONSTRAINT ck_accounting_config_period_order
        CHECK (period_start IS NULL OR period_end IS NULL OR period_end >= period_start);

-- 2. finance.account_mappings (BR-09 non-destructive deactivate/reactivate + case-insensitive unique code)
ALTER TABLE finance.account_mappings
    ADD COLUMN IF NOT EXISTS active            boolean NOT NULL DEFAULT true,
    ADD COLUMN IF NOT EXISTS adjustment_reason text;

CREATE UNIQUE INDEX IF NOT EXISTS ux_account_mappings_config_account_code
    ON finance.account_mappings (config_id, lower(btrim(account_code)))
    WHERE account_code IS NOT NULL AND btrim(account_code) <> '';

-- 3. finance.export_runs (immutable export snapshot, overlap audit, CSV/JSON bytes; admin.files only takes PDF/images)
ALTER TABLE finance.export_runs
    ADD COLUMN IF NOT EXISTS reference           text,
    ADD COLUMN IF NOT EXISTS accounting_system   text,
    ADD COLUMN IF NOT EXISTS export_mode         text,
    ADD COLUMN IF NOT EXISTS scopes              text,
    ADD COLUMN IF NOT EXISTS approval_status     text NOT NULL DEFAULT 'PENDING',
    ADD COLUMN IF NOT EXISTS reconciled_by       bigint,
    ADD COLUMN IF NOT EXISTS approved_at         timestamptz,
    ADD COLUMN IF NOT EXISTS approval_note       text,
    ADD COLUMN IF NOT EXISTS idempotency_key     text,
    ADD COLUMN IF NOT EXISTS request_fingerprint text,
    ADD COLUMN IF NOT EXISTS overlap_flag        boolean NOT NULL DEFAULT false,
    ADD COLUMN IF NOT EXISTS overlap_refs        text,
    ADD COLUMN IF NOT EXISTS overlap_reason      text,
    ADD COLUMN IF NOT EXISTS error_message       text,
    ADD COLUMN IF NOT EXISTS mapping_snapshot    text,
    ADD COLUMN IF NOT EXISTS export_lines        text,
    ADD COLUMN IF NOT EXISTS file_name           text,
    ADD COLUMN IF NOT EXISTS content_type        text,
    ADD COLUMN IF NOT EXISTS size_bytes          integer,
    ADD COLUMN IF NOT EXISTS content             bytea;

ALTER TABLE finance.export_runs
    ADD CONSTRAINT ck_export_runs_system
        CHECK (accounting_system IS NULL OR accounting_system IN ('QUICKBOOKS', 'XERO', 'CSV_FILE')),
    ADD CONSTRAINT ck_export_runs_mode
        CHECK (export_mode IS NULL OR export_mode IN ('FILE_EXPORT', 'API_SYNC')),
    ADD CONSTRAINT ck_export_runs_approval_status
        CHECK (approval_status IN ('PENDING', 'APPROVED')),
    ADD CONSTRAINT ck_export_runs_period_order
        CHECK (period_start IS NULL OR period_end IS NULL OR period_end >= period_start) NOT VALID,
    ADD CONSTRAINT fk_export_runs_reconciled_by
        FOREIGN KEY (reconciled_by) REFERENCES auth.users (id) NOT VALID;

CREATE UNIQUE INDEX IF NOT EXISTS ux_export_runs_reference
    ON finance.export_runs (reference)
    WHERE reference IS NOT NULL;

CREATE UNIQUE INDEX IF NOT EXISTS ux_export_runs_idempotency_key
    ON finance.export_runs (idempotency_key)
    WHERE idempotency_key IS NOT NULL;

CREATE INDEX IF NOT EXISTS ix_export_runs_created_at
    ON finance.export_runs (created_at DESC);

CREATE INDEX IF NOT EXISTS ix_export_runs_period
    ON finance.export_runs (period_start, period_end);
