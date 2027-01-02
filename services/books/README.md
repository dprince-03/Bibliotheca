# books

Keeps each organisation's catalogue (BOK-01 to BOK-04, BOK-08, BOK-09). Every call is in [the workflow](../../docs/workflows/books.md).

- **Books** are drafts until published. Readers see published books only; row-level security enforces it.
- **ISBN look-ups** ask Open Library (`OPEN_LIBRARY_URL`) for at most 4 seconds.
- **Events:** `books.book.published.v1`, also when a published book changes, and `books.book.withdrawn.v1`. Each carries the book's version: listeners ignore an older one.

Not built yet: imports (with the Rust worker), files of digital books (slice 6), authors' submissions (slice 8), reviews (slice 9) and complaints (slice 11).

| | |
| --- | --- |
| Owns | Books, formats, contributors, rights, approvals, reviews and ratings |
| Store | PostgreSQL |
| Language | Java, Spring Boot |
| Ships in | release 1 |
| Rust workers | `services/books/workers` |

The full description, its REST resources and its events are in [docs/SERVICES.md](../../docs/SERVICES.md). Contracts: `contracts/openapi/books/v1.yaml` and `contracts/proto/bibliotheca/books/v1/`.

## Run it

Copy `.env.example` to `.env` first.

- `make dev`: start the local dependencies (`compose.dev.yml`) and run the service
- `make test`: tests (Docker must be running for Testcontainers)
- `make lint`: formatting check (`./gradlew spotlessApply` fixes it)
- `make build`: compile, test and package; `make image` builds the container

## Layout

`src/main/java/org/bibliotheca/books/` has the layers `api`, `application`, `domain`, `infrastructure` and `config` (docs/PROJECT_STRUCTURE.md). Migrations: `src/main/resources/db/migration/`.

## Before the first deploy

The checklist in [docs/SERVICES.md](../../docs/SERVICES.md#per-service-checklist): contracts, migrations, outbox and processed-events tables, probes and metrics, telemetry, Helm values, CI, dashboards and alerts, and a runbook in `docs/runbooks/`.
