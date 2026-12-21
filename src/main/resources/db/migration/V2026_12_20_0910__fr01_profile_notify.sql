-- FR-01 My profile: the user's general notification channels (S-13.7). Per-event choices stay in
-- admin.notification_preferences (FR-56).
ALTER TABLE auth.users
    ADD COLUMN IF NOT EXISTS notify_in_app boolean NOT NULL DEFAULT true,
    ADD COLUMN IF NOT EXISTS notify_email  boolean NOT NULL DEFAULT true,
    ADD COLUMN IF NOT EXISTS notify_sms    boolean NOT NULL DEFAULT false;

COMMENT ON COLUMN auth.users.notify_in_app IS 'FR-01 My profile: notifications in the app';
COMMENT ON COLUMN auth.users.notify_email IS 'FR-01 My profile: notifications by e-mail';
COMMENT ON COLUMN auth.users.notify_sms IS 'FR-01 My profile: notifications by SMS (once an SMS provider is approved)';
