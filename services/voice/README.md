# voice

A runnable shell: it starts, answers `/healthz` and `/readyz`, and has one passing test. No business logic yet. This service ships in batch 5 (rich media); build it then, not before.

| | |
| --- | --- |
| Owns | Voice calls (separate from video so one failing doesn't stop the other) |
| Store | PostgreSQL |
| Language | Java, Spring Boot |
| Ships in | batch 5 (rich media) |

The full description, its REST resources and its events are in [docs/SERVICES.md](../../docs/SERVICES.md). Contracts: `contracts/openapi/voice/v1.yaml` and `contracts/proto/bibliotheca/voice/v1/`.

## Run it

Copy `.env.example` to `.env` first.

- `make dev`: start the local dependencies (`compose.dev.yml`) and run the service
- `make test`: tests (Docker must be running for Testcontainers)
- `make lint`: formatting check (`./gradlew spotlessApply` fixes it)
- `make build`: compile, test and package; `make image` builds the container

## Layout

`src/main/java/org/bibliotheca/voice/` has the layers `api`, `application`, `domain`, `infrastructure` and `config` (docs/PROJECT_STRUCTURE.md). Migrations: `src/main/resources/db/migration/`.

## Before the first deploy

The checklist in [docs/SERVICES.md](../../docs/SERVICES.md#per-service-checklist): contracts, migrations, outbox and processed-events tables, probes and metrics, telemetry, Helm values, CI, dashboards and alerts, and a runbook in `docs/runbooks/`.
