-- FR-01 / FR-02: the user and role columns the SRS (FR-01 and FR-02 "Data") and the frontend user screens need.
-- Additive only: new columns are nullable or have a default, nothing is dropped or renamed (BR-09).

-- auth.users: employee ID (sign-in with e-mail or employee ID, FR-01.1 / FR-02.2), site or team, language,
-- and the "must change password" flag (FR-01.12, FR-02.3).
ALTER TABLE auth.users ADD COLUMN IF NOT EXISTS employee_id text;
ALTER TABLE auth.users ADD COLUMN IF NOT EXISTS site_team text;
ALTER TABLE auth.users ADD COLUMN IF NOT EXISTS language text NOT NULL DEFAULT 'en';
ALTER TABLE auth.users ADD COLUMN IF NOT EXISTS must_change_password boolean NOT NULL DEFAULT false;

ALTER TABLE auth.users ADD CONSTRAINT ck_users_language CHECK (language IN ('en', 'si', 'ta'));
ALTER TABLE auth.users ADD CONSTRAINT ck_users_employee_id_length CHECK (employee_id IS NULL OR length(employee_id) BETWEEN 1 AND 32);

-- Employee IDs are unique without regard to case (EMPLOYEE_ID_TAKEN), but optional.
CREATE UNIQUE INDEX uq_users_employee_id ON auth.users (lower(employee_id)) WHERE employee_id IS NOT NULL;

COMMENT ON COLUMN auth.users.employee_id IS 'FR-02 employee ID, unique (case-insensitive); can be used to sign in';
COMMENT ON COLUMN auth.users.site_team IS 'FR-02 site or team shown on the user list';
COMMENT ON COLUMN auth.users.language IS 'FR-01 preferred language: en, si or ta';
COMMENT ON COLUMN auth.users.must_change_password IS 'FR-01.12 the user may only change their password until they do';

-- auth.roles: "MFA required" and "external" flags from the FR-01 role data.
ALTER TABLE auth.roles ADD COLUMN IF NOT EXISTS mfa_required boolean NOT NULL DEFAULT false;
ALTER TABLE auth.roles ADD COLUMN IF NOT EXISTS external boolean NOT NULL DEFAULT false;

COMMENT ON COLUMN auth.roles.mfa_required IS 'FR-01.4 users with this role must use an authenticator code';
COMMENT ON COLUMN auth.roles.external IS 'FR-01 role for people outside the company (customer portal)';

-- FR-01.4: MFA is always required for the Administrator. The customer portal role is external.
UPDATE auth.roles SET mfa_required = true WHERE code = 'ADMIN';
UPDATE auth.roles SET external = true WHERE code = 'CUSTOMER';

-- auth.user_mfa: one row per user (enrolment is an upsert).
CREATE UNIQUE INDEX uq_user_mfa_user_id ON auth.user_mfa (user_id);

-- Trusted devices are looked up by the hash of the device cookie.
CREATE INDEX ix_trusted_devices_device_hash ON auth.trusted_devices (device_hash);
