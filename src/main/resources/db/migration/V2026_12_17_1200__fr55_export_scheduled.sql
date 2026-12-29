-- FR-55 export and scheduled reports.
-- Constraints are NOT VALID so rows saved before this FR was built do not stop the migration; every new or changed row is checked.

-- Schedules: the period a run covers, and the allowed values (the frontend's utils/schedule.ts).
-- day: WEEKLY uses day_of_week (1 = Monday ... 7 = Sunday), MONTHLY uses day_of_month (1-28, so every month has it).
ALTER TABLE reporting.report_schedules
    ADD COLUMN IF NOT EXISTS coverage text NOT NULL DEFAULT 'SNAPSHOT';

ALTER TABLE reporting.report_schedules
    ADD CONSTRAINT ck_report_schedules_name      CHECK (name IS NOT NULL AND length(btrim(name)) > 0) NOT VALID,
    ADD CONSTRAINT ck_report_schedules_frequency CHECK (frequency IN ('DAILY', 'WEEKLY', 'MONTHLY')) NOT VALID,
    ADD CONSTRAINT ck_report_schedules_format    CHECK (format IN ('CSV', 'XLSX', 'PDF')) NOT VALID,
    ADD CONSTRAINT ck_report_schedules_coverage  CHECK (coverage IN ('PREVIOUS_DAY', 'PREVIOUS_WEEK', 'PREVIOUS_MONTH', 'SNAPSHOT')),
    ADD CONSTRAINT ck_report_schedules_day       CHECK ((day_of_week IS NULL OR day_of_week BETWEEN 1 AND 7)
                                                    AND (day_of_month IS NULL OR day_of_month BETWEEN 1 AND 28)) NOT VALID,
    ADD CONSTRAINT ck_report_schedules_recipients CHECK (recipients IS NULL OR jsonb_typeof(recipients) = 'array') NOT VALID;

CREATE INDEX IF NOT EXISTS ix_report_schedules_due ON reporting.report_schedules (next_run_at) WHERE active;

-- Runs: what was sent and to whom, and the file itself (reports are small; admin.files only takes PDF and images).
ALTER TABLE reporting.report_runs
    ADD COLUMN IF NOT EXISTS format        text,
    ADD COLUMN IF NOT EXISTS recipients    text,
    ADD COLUMN IF NOT EXISTS file_name     text,
    ADD COLUMN IF NOT EXISTS content_type  text,
    ADD COLUMN IF NOT EXISTS size_bytes    integer,
    ADD COLUMN IF NOT EXISTS content       bytea;

ALTER TABLE reporting.report_runs
    ADD CONSTRAINT ck_report_runs_format   CHECK (format IS NULL OR format IN ('CSV', 'XLSX', 'PDF')),
    ADD CONSTRAINT ck_report_runs_attempts CHECK (attempts >= 0),
    ADD CONSTRAINT fk_report_runs_requested_by FOREIGN KEY (requested_by) REFERENCES auth.users (id) NOT VALID;

CREATE INDEX IF NOT EXISTS ix_report_runs_created_at ON reporting.report_runs (created_at DESC);
CREATE INDEX IF NOT EXISTS ix_report_runs_requested_by ON reporting.report_runs (requested_by);

-- Share links: only the SHA-256 of the token is stored.
ALTER TABLE reporting.shared_links
    ADD CONSTRAINT ck_shared_links_expires CHECK (expires_at IS NOT NULL) NOT VALID,
    ADD CONSTRAINT fk_shared_links_created_by FOREIGN KEY (created_by) REFERENCES auth.users (id) NOT VALID;
CREATE INDEX IF NOT EXISTS ix_shared_links_created_by ON reporting.shared_links (created_by);
