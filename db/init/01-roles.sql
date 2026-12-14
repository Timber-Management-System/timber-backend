-- Runs once, the first time the dev database container starts (compose.dev.yml).
-- Two users: timber_migrator owns the tables (Flyway), timber_app is what the API uses (no DDL, no DELETE).
-- Dev passwords only. Production users and passwords are created by an admin (docs/14-deployment.md).
CREATE ROLE timber_migrator LOGIN PASSWORD 'migrator_dev_password';
CREATE ROLE timber_app LOGIN PASSWORD 'app_dev_password';
CREATE DATABASE timbertrack OWNER timber_migrator;
\connect timbertrack
CREATE EXTENSION IF NOT EXISTS citext;
GRANT CONNECT ON DATABASE timbertrack TO timber_app;
