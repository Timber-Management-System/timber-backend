-- Grants for the application database user (timber_app). The app can read, insert and update. It cannot
-- DELETE (BR-09) except on the session tables (expired sessions are removed) and the user-role link table.
-- Skipped when the role does not exist (for example in the embedded test database).
DO $$
DECLARE
    s text;
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'timber_app') THEN
        FOREACH s IN ARRAY ARRAY['admin', 'auth', 'licence', 'site', 'felling', 'transport', 'sawmill', 'inventory', 'sales', 'procurement', 'finance', 'reporting']
        LOOP
            EXECUTE format('GRANT USAGE ON SCHEMA %I TO timber_app', s);
            EXECUTE format('GRANT SELECT, INSERT, UPDATE ON ALL TABLES IN SCHEMA %I TO timber_app', s);
            EXECUTE format('GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA %I TO timber_app', s);
            EXECUTE format('ALTER DEFAULT PRIVILEGES IN SCHEMA %I GRANT SELECT, INSERT, UPDATE ON TABLES TO timber_app', s);
            EXECUTE format('ALTER DEFAULT PRIVILEGES IN SCHEMA %I GRANT USAGE, SELECT ON SEQUENCES TO timber_app', s);
        END LOOP;
        GRANT DELETE ON auth.spring_session, auth.spring_session_attributes, auth.user_roles TO timber_app;
    END IF;
END
$$;
