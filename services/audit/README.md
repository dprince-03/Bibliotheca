# audit

Keeps an append-only record of sensitive actions for 7 years (docs/SECURITY_AND_PRIVACY.md). Built in slice 0 (`feat/s0-audit`).

- **In:** `audit.action.recorded.v1`, which any service publishes through its outbox (docs/EVENTS_AND_JOBS.md). IDs and codes only. The event ID is the record's ID, so a repeat adds nothing.
- **Out:** `GET /v1/audit-events`, newest first, with filters and a cursor. Needs the `audit.read` role.
- The database refuses updates and truncation, and deletes only records older than 7 years.
- An invalid event is skipped, logged by position and rule, and counted in `audit_events_rejected_total`. Other failures are retried until they succeed.
- It uses the platform library (`services/platform`) for the token check, errors and IDs. Run `make publish-local` there before building here on a new machine.

| | |
| --- | --- |
| Owns | Append-only record of sensitive actions |
| Store | PostgreSQL |
| Language | Java, Spring Boot |
| Ships in | release 1 |

The full description, its REST resources and its events are in [docs/SERVICES.md](../../docs/SERVICES.md). Contracts: `contracts/openapi/audit/v1.yaml` and `contracts/proto/bibliotheca/audit/v1/`.

## Run it

Copy `.env.example` to `.env` first.

- `make dev`: start the local dependencies (`compose.dev.yml`) and run the service
- `make test`: tests (Docker must be running for Testcontainers)
- `make lint`: formatting check (`./gradlew spotlessApply` fixes it)
- `make build`: compile, test and package; `make image` builds the container

## Layout

`src/main/java/org/bibliotheca/audit/` has the layers `api`, `application`, `domain`, `infrastructure` and `config` (docs/PROJECT_STRUCTURE.md). Migrations: `src/main/resources/db/migration/`.

## Before the first deploy

The checklist in [docs/SERVICES.md](../../docs/SERVICES.md#per-service-checklist): contracts, migrations, outbox and processed-events tables, probes and metrics, telemetry, Helm values, CI, dashboards and alerts, and a runbook in `docs/runbooks/`.
