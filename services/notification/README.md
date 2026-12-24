# notification

A runnable shell: it starts, answers `/healthz` and `/readyz`, and has one passing test. No business logic yet.

| | |
| --- | --- |
| Owns | Who, which channel, when; preferences, quiet hours, in-app inbox, push |
| Store | MongoDB |
| Language | Java, Spring Boot |
| Ships in | release 1 |

The full description, its REST resources and its events are in [docs/SERVICES.md](../../docs/SERVICES.md). Contracts: `contracts/openapi/notification/v1.yaml` and `contracts/proto/bibliotheca/notification/v1/`.

## Run it

Copy `.env.example` to `.env` first.

- `make dev`: start the local dependencies (`compose.dev.yml`) and run the service
- `make test`: tests (Docker must be running for Testcontainers)
- `make lint`: formatting check (`./gradlew spotlessApply` fixes it)
- `make build`: compile, test and package; `make image` builds the container

## Layout

`src/main/java/org/bibliotheca/notification/` has the layers `api`, `application`, `domain`, `infrastructure` and `config` (docs/PROJECT_STRUCTURE.md).

## Before the first deploy

The checklist in [docs/SERVICES.md](../../docs/SERVICES.md#per-service-checklist): contracts, migrations, outbox and processed-events tables, probes and metrics, telemetry, Helm values, CI, dashboards and alerts, and a runbook in `docs/runbooks/`.
