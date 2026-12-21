\set ON_ERROR_STOP on
\ir verify.sql

DROP DATABASE IF EXISTS booking WITH (FORCE);
CREATE DATABASE booking;
REVOKE ALL ON DATABASE booking FROM PUBLIC;
GRANT CONNECT, CREATE ON DATABASE booking TO booking_migrate;
GRANT CONNECT ON DATABASE booking TO booking_app;

\connect booking
ALTER SCHEMA public OWNER TO booking_migrate;
