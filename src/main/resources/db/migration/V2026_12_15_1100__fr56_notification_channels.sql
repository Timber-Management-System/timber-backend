-- FR-56 Notifications: "clear" hides a notification for its user (the row stays, BR-09), e-mail delivery
-- status (FR-56.5) and an SMS channel choice per event (FR-56.6, used once an SMS provider is approved).
ALTER TABLE admin.notifications
    ADD COLUMN IF NOT EXISTS cleared_at   timestamptz,
    ADD COLUMN IF NOT EXISTS email_status text;

ALTER TABLE admin.notifications
    ADD CONSTRAINT ck_notifications_email_status CHECK (email_status IS NULL OR email_status IN ('PENDING', 'SENT', 'FAILED'));

ALTER TABLE admin.notification_preferences
    ADD COLUMN IF NOT EXISTS sms boolean NOT NULL DEFAULT false;

-- The bell: a user's notifications that are not cleared, newest first.
CREATE INDEX IF NOT EXISTS ix_notifications_user_created ON admin.notifications (user_id, created_at DESC) WHERE cleared_at IS NULL;
