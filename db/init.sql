\set ON_ERROR_STOP on
\getenv app_password APP_PASSWORD
\getenv migrate_password MIGRATE_PASSWORD

BEGIN;
CREATE ROLE booking_app LOGIN PASSWORD :'app_password';
CREATE ROLE booking_migrate LOGIN PASSWORD :'migrate_password';
REVOKE CONNECT ON DATABASE postgres, template1 FROM PUBLIC;

CREATE SCHEMA stand_private;
CREATE TABLE stand_private.marker (stand text PRIMARY KEY);
INSERT INTO stand_private.marker VALUES ('app-gens-test-migrations');
COMMIT;
\i /bench/db/reset.sql
