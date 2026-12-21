\set ON_ERROR_STOP on
\ir verify.sql
\connect booking

BEGIN;
-- Only application schemas owned by the role that ran the migrations.
SELECT format('GRANT USAGE ON SCHEMA %I TO booking_app', nspname)
FROM pg_namespace
WHERE nspowner = 'booking_migrate'::regrole
\gexec

SELECT format(
    'GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA %I TO booking_app',
    nspname
)
FROM pg_namespace
WHERE nspowner = 'booking_migrate'::regrole
\gexec

SELECT format('GRANT USAGE ON ALL SEQUENCES IN SCHEMA %I TO booking_app', nspname)
FROM pg_namespace
WHERE nspowner = 'booking_migrate'::regrole
\gexec
COMMIT;
