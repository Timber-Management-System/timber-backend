-- FR-58 Backup and configuration.
-- The application never runs pg_dump (SDD 6.12): "run now" and "restore" write request rows that the backup
-- container picks up; the container reports each result back to /api/v1/internal/backups.

-- A restore request on the backup to restore (FR-58.3); a SAFETY backup row is written at the same time.
ALTER TABLE admin.backups
    ADD COLUMN IF NOT EXISTS restore_requested_at timestamptz,
    ADD COLUMN IF NOT EXISTS restore_requested_by bigint,
    ADD COLUMN IF NOT EXISTS restored_at          timestamptz,
    ADD COLUMN IF NOT EXISTS restore_error        text;

-- The schedule as screen S-23 shows it (FR-58.5): time of day, retention days, storage and failure e-mail.
ALTER TABLE admin.backup_schedule
    ADD COLUMN IF NOT EXISTS run_time          time NOT NULL DEFAULT '02:00',
    ADD COLUMN IF NOT EXISTS storage_location  text NOT NULL DEFAULT 'LOCAL',
    ADD COLUMN IF NOT EXISTS notify_on_failure boolean NOT NULL DEFAULT true;

ALTER TABLE admin.backup_schedule
    ADD CONSTRAINT ck_backup_schedule_storage CHECK (storage_location IN ('LOCAL', 'CLOUD')),
    ADD CONSTRAINT ck_backup_schedule_keep_daily CHECK (keep_daily IS NULL OR keep_daily BETWEEN 1 AND 3650);

UPDATE admin.backup_schedule SET keep_daily = 14 WHERE keep_daily IS NULL OR keep_daily < 14;

-- FR-58.6: the "general" section the frontend applies for every user (company name, date format ...).
INSERT INTO admin.system_settings (section, "values")
SELECT 'general', jsonb_build_object(
        'companyName', COALESCE(c."values"->>'name', 'TimberTrack'),
        'registrationNo', '', 'phone', '', 'email', '', 'address', '', 'logoUrl', NULL,
        'currency', COALESCE(c."values"->>'currency', 'LKR'),
        'dateFormat', 'dd/MM/yyyy',
        'timeZone', COALESCE(c."values"->>'timezone', 'Asia/Colombo'),
        'lengthUnit', 'm', 'language', 'en', 'fiscalYearStartMonth', 4)
  FROM admin.system_settings c
 WHERE c.section = 'company'
ON CONFLICT (section) DO NOTHING;

-- The security section in the frontend's keys. passwordMinLength mirrors what FR-01 enforces today (8).
UPDATE admin.system_settings
   SET "values" = jsonb_build_object(
        'sessionTimeoutMinutes', COALESCE(("values"->>'sessionTimeoutMinutes')::int, 30),
        'maxFailedLogins', COALESCE(("values"->>'lockoutAttempts')::int, 5),
        'lockoutMinutes', COALESCE(("values"->>'lockoutMinutes')::int, 15),
        'passwordMinLength', 8,
        'passwordExpiryDays', 0,
        'passwordHistoryCount', 5,
        'requireUppercase', true, 'requireNumber', true, 'requireSpecialChar', true,
        'mfaForAdmins', COALESCE(("values"->>'mfaRequiredForAdmins')::boolean, true),
        'mfaForAll', false),
       version = version + 1, updated_at = now()
 WHERE section = 'security' AND NOT ("values" ? 'maxFailedLogins');

INSERT INTO admin.system_settings (section, "values")
VALUES ('backup', '{"storageLimitBytes": 53687091200}')
ON CONFLICT (section) DO NOTHING;
