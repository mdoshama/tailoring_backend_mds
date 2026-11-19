# MDs Bespoke Tailor — Backend

Spring Boot 4 (Java 25) API for the public MDs Bespoke Tailor storefront.

## Run locally

1. `cp .env.example .env` and set `DB_PASSWORD` (skip if `.env` already exists).
2. Start PostgreSQL: `docker compose up -d`
   (or Homebrew Postgres + `scripts/create-local-db.sql`).
3. Run: `./mvnw spring-boot:run` (profile `local` is the default).
4. Check: `curl http://localhost:8080/api/v1/public/status` → `{"status":"ok"}`

## Profiles

| Profile | Use | Config |
| --- | --- | --- |
| `local` (default) | Development | `application-local.yaml` + `.env` |
| `prod` | Production | `application-prod.yaml`, all values from env vars |

Production env vars: `SPRING_PROFILES_ACTIVE=prod`, `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`,
`APP_CORS_ALLOWED_ORIGINS` (comma-separated), optional `PORT`, `DB_POOL_SIZE`.

## Security baseline

- Deny by default: only `/api/v1/public/**` and `/actuator/health|info` are open.
- Stateless, no HTTP Basic/form login; strict security headers (CSP, HSTS, frame deny, no-referrer).
- CORS restricted to configured origins.
- Errors returned as RFC 9457 problem JSON; no stack traces or internals.
- Request id on every response (`X-Request-Id`) and log line.
- Schema owned by Flyway (`src/main/resources/db/migration`); Hibernate only validates.
- UUID primary keys, optimistic locking via `BaseEntity`.
- Secrets only in env vars / git-ignored `.env`.
