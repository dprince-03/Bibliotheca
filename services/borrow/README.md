# borrow

Lends books. So far it keeps the printed copies on each shelf (BOK-05). Every call is in [the workflow](../../docs/workflows/borrow.md).

- **Copies** have a barcode, a branch and a status. `books` confirms the book and `library` the branch before one is added.
- **Event:** `borrow.copy.availability-changed.v1`, with how many copies of a book a branch has now, for `search`.

Not built yet: reservations, loans and fines (slice 5), digital access (slice 6).

## Settings

| Setting | What it is for |
| --- | --- |
| `DATABASE_URL`, `DATABASE_USER`, `DATABASE_PASSWORD` | PostgreSQL. An ordinary role: superusers skip row-level security |
| `KAFKA_BOOTSTRAP_SERVERS` | Events |
| `TOKEN_JWKS_URI`, `TOKEN_AUDIENCE`, `TOKEN_ISSUER` | The token check |
| `AUTH_URL`, `BOOKS_URL`, `LIBRARY_URL` | A service token, and checking books and branches |
| `SERVICE_SECRET` | This service's own (ADR 0024). Without it, adding a copy answers 503 |

| | |
| --- | --- |
| Owns | Copies, reservations, loans, renewals, fines, digital access, licence seats and queues |
| Store | PostgreSQL |
| Language | Java, Spring Boot |
| Ships in | release 1 |

The full description, its REST resources and its events are in [docs/SERVICES.md](../../docs/SERVICES.md). Contracts: `contracts/openapi/borrow/v1.yaml` and `contracts/proto/bibliotheca/borrow/v1/`.

## Run it

Copy `.env.example` to `.env` first.

- `make dev`: start the local dependencies (`compose.dev.yml`) and run the service
- `make test`: tests (Docker must be running for Testcontainers)
- `make lint`: formatting check (`./gradlew spotlessApply` fixes it)
- `make build`: compile, test and package; `make image` builds the container

## Layout

`src/main/java/org/bibliotheca/borrow/` has the layers `api`, `application`, `domain`, `infrastructure` and `config` (docs/PROJECT_STRUCTURE.md). Migrations: `src/main/resources/db/migration/`.

## Before the first deploy

The checklist in [docs/SERVICES.md](../../docs/SERVICES.md#per-service-checklist): contracts, migrations, outbox and processed-events tables, probes and metrics, telemetry, Helm values, CI, dashboards and alerts, and a runbook in `docs/runbooks/`.
