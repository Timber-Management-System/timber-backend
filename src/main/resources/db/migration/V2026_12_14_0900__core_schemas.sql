-- Platform setup: extensions, one schema per module, shared helper functions and the core tables.
-- Owned by the platform team (@chathuka55, @Pasinduteshan7). Feature developers add their own migrations; never edit this file.

-- citext gives case-insensitive e-mail columns. On a managed database where the migrator is not allowed to
-- create extensions, an admin runs "CREATE EXTENSION citext;" once (see docs/06-database-guide.md).
CREATE EXTENSION IF NOT EXISTS citext WITH SCHEMA public;

CREATE SCHEMA IF NOT EXISTS admin;
CREATE SCHEMA IF NOT EXISTS auth;
CREATE SCHEMA IF NOT EXISTS licence;
CREATE SCHEMA IF NOT EXISTS site;
CREATE SCHEMA IF NOT EXISTS felling;
CREATE SCHEMA IF NOT EXISTS transport;
CREATE SCHEMA IF NOT EXISTS sawmill;
CREATE SCHEMA IF NOT EXISTS inventory;
CREATE SCHEMA IF NOT EXISTS sales;
CREATE SCHEMA IF NOT EXISTS procurement;
CREATE SCHEMA IF NOT EXISTS finance;
CREATE SCHEMA IF NOT EXISTS reporting;

-- BR-09: some tables are append-only. This trigger function blocks UPDATE and DELETE on them.
CREATE OR REPLACE FUNCTION admin.forbid_update_delete() RETURNS trigger
    LANGUAGE plpgsql AS $$
BEGIN
    RAISE EXCEPTION 'BR-09: % on %.% is not allowed (append-only table)', TG_OP, TG_TABLE_SCHEMA, TG_TABLE_NAME
        USING ERRCODE = 'P0001';
END;
$$;

-- Running numbers for reference columns (WO-2026-000001, INV-2026-000001 ...). Used by ReferenceGenerator.
CREATE TABLE admin.reference_counters (
    prefix      text    NOT NULL,
    year        integer NOT NULL,
    last_value  bigint  NOT NULL,
    PRIMARY KEY (prefix, year)
);

-- ShedLock: makes sure a scheduled job runs on one server only.
CREATE TABLE admin.shedlock (
    name        varchar(64)  NOT NULL PRIMARY KEY,
    lock_until  timestamptz  NOT NULL,
    locked_at   timestamptz  NOT NULL,
    locked_by   varchar(255) NOT NULL
);

-- FR-58 system settings: one JSON document per section (company, security, notifications ...).
CREATE TABLE admin.system_settings (
    section     text        PRIMARY KEY,
    "values"    jsonb       NOT NULL DEFAULT '{}'::jsonb,
    version     bigint      NOT NULL DEFAULT 0,
    updated_by  bigint,
    updated_at  timestamptz NOT NULL DEFAULT now()
);
