-- Only if you use a Homebrew PostgreSQL instead of Docker.
-- Replace the password with DB_PASSWORD from your .env, then run:
--   psql postgres -f scripts/create-local-db.sql
CREATE ROLE mds_tailor WITH LOGIN PASSWORD 'replace-with-DB_PASSWORD-from-.env';
CREATE DATABASE mds_tailor OWNER mds_tailor;
