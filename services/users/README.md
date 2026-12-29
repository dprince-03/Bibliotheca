# users

People: their accounts, profiles and preferences (slice 1, being built in `feat/s1-users`).

- **People** (ACC-12): made on `auth.account.registered.v1`, or on the first call to `/v1/me` if the event is late. Statuses: invited, active, suspended, being deleted, deleted.
- **Profile** (`GET`/`PATCH /v1/me`): display name, language and country, all optional. Changes are JSON Merge Patch.
- **Preferences** (`GET`/`PATCH /v1/me/preferences`, RD-03, RD-10): low-data mode and how books look.
- **Deletion** (`POST`/`GET`/`DELETE /v1/me/deletion`, ACC-07): 30 days to cancel; then an hourly sweep erases the profile and preferences and publishes `users.account.deleted.v1`.
- No email address: it is kept only in `auth` (ADR 0023).

Settings (environment variables): `DATABASE_URL`, `DATABASE_USER`, `DATABASE_PASSWORD`, `KAFKA_BOOTSTRAP_SERVERS`, `TOKEN_JWKS_URI`, `TOKEN_AUDIENCE`, `TOKEN_ISSUER`.

| | |
| --- | --- |
| Owns | People, profiles, preferences, family links, staff and school role grants, account deletion |
| Store | PostgreSQL |
| Language | Java, Spring Boot |
| Ships in | release 1 |

The full description, its REST resources and its events are in [docs/SERVICES.md](../../docs/SERVICES.md). Contracts: `contracts/openapi/users/v1.yaml` and `contracts/proto/bibliotheca/users/v1/`.

## Run it

Copy `.env.example` to `.env` first.

- `make dev`: start the local dependencies (`compose.dev.yml`) and run the service
- `make test`: tests (Docker must be running for Testcontainers)
- `make lint`: formatting check (`./gradlew spotlessApply` fixes it)
- `make build`: compile, test and package; `make image` builds the container

## Layout

`src/main/java/org/bibliotheca/users/` has the layers `api`, `application`, `domain`, `infrastructure` and `config` (docs/PROJECT_STRUCTURE.md). Migrations: `src/main/resources/db/migration/`.

## Before the first deploy

The checklist in [docs/SERVICES.md](../../docs/SERVICES.md#per-service-checklist): contracts, migrations, outbox and processed-events tables, probes and metrics, telemetry, Helm values, CI, dashboards and alerts, and a runbook in `docs/runbooks/`.
