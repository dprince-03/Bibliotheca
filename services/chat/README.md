# chat

A runnable shell: it starts, answers `/healthz` and `/readyz`, and has one passing test. No business logic yet. This service ships in batch 2 (community); build it then, not before.

| | |
| --- | --- |
| Owns | Conversations, messages, shared inboxes, message requests |
| Store | MongoDB |
| Language | Java, Spring Boot |
| Ships in | batch 2 (community) |

The full description, its REST resources and its events are in [docs/SERVICES.md](../../docs/SERVICES.md). Contracts: `contracts/openapi/chat/v1.yaml` and `contracts/proto/bibliotheca/chat/v1/`.

## Run it

Copy `.env.example` to `.env` first.

- `make dev`: start the local dependencies (`compose.dev.yml`) and run the service
- `make test`: tests (Docker must be running for Testcontainers)
- `make lint`: formatting check (`./gradlew spotlessApply` fixes it)
- `make build`: compile, test and package; `make image` builds the container

## Layout

`src/main/java/org/bibliotheca/chat/` has the layers `api`, `application`, `domain`, `infrastructure` and `config` (docs/PROJECT_STRUCTURE.md).

## Before the first deploy

The checklist in [docs/SERVICES.md](../../docs/SERVICES.md#per-service-checklist): contracts, migrations, outbox and processed-events tables, probes and metrics, telemetry, Helm values, CI, dashboards and alerts, and a runbook in `docs/runbooks/`.
