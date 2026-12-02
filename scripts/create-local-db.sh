#!/usr/bin/env bash
# Creates the local database and user from the values in .env.
# For a Homebrew (non-Docker) PostgreSQL. Safe to run more than once.
#   ./scripts/create-local-db.sh
set -euo pipefail
cd "$(dirname "$0")/.."

if [[ ! -f .env ]]; then
  echo "No .env found. Run: cp .env.example .env  (then set DB_PASSWORD)" >&2
  exit 1
fi
set -a; source .env; set +a

psql -v ON_ERROR_STOP=1 -d postgres \
  -v db_user="$DB_USERNAME" -v db_pass="$DB_PASSWORD" -v db_name="$DB_NAME" <<'SQL'
SELECT format('CREATE ROLE %I LOGIN PASSWORD %L', :'db_user', :'db_pass')
WHERE NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = :'db_user') \gexec
SELECT format('ALTER ROLE %I PASSWORD %L', :'db_user', :'db_pass') \gexec
SELECT format('CREATE DATABASE %I OWNER %I', :'db_name', :'db_user')
WHERE NOT EXISTS (SELECT 1 FROM pg_database WHERE datname = :'db_name') \gexec
SQL

echo "Database '$DB_NAME' and user '$DB_USERNAME' are ready on localhost:${DB_PORT:-5432}."
