# files

Takes uploads straight to object storage, has them scanned, and gives short-lived download links to whoever the owning service says. Every call: [docs/workflows/files.md](../../docs/workflows/files.md).

Not built yet: the Rust worker that scans (`feat/s2-files-workers`), so an upload stays "checking"; and `library`'s answers about who may download (`feat/s2-library-files`), so a link answers 503.

| | |
| --- | --- |
| Owns | File records, uploads, checks, short-lived links, LCP licences |
| Store | PostgreSQL + object storage |
| Language | Java, Spring Boot |
| Ships in | release 1 |
| Rust workers | `services/files/workers` |

The full description, its REST resources and its events are in [docs/SERVICES.md](../../docs/SERVICES.md). Contracts: `contracts/openapi/files/v1.yaml` and `contracts/proto/bibliotheca/files/v1/`.

## Settings

| Variable | What it is for |
| --- | --- |
| `DATABASE_URL`, `DATABASE_USER`, `DATABASE_PASSWORD` | PostgreSQL. The user must be an ordinary one: row-level security does not hold a superuser |
| `KAFKA_BOOTSTRAP_SERVERS` | Events |
| `RABBITMQ_HOST`, `RABBITMQ_PORT`, `RABBITMQ_USER`, `RABBITMQ_PASSWORD` | Scan jobs and their answers |
| `TOKEN_JWKS_URI`, `TOKEN_AUDIENCE`, `TOKEN_ISSUER` | Checking access tokens |
| `AUTH_URL`, `SERVICE_SECRET` | A service token (ADR 0024). Without the secret everything works except download links, which answer 503 |
| `LIBRARY_URL` | Who to ask about library documents |
| `S3_ENDPOINT`, `S3_REGION`, `S3_ACCESS_KEY`, `S3_SECRET_KEY` | Object storage, as this service reaches it |
| `S3_PUBLIC_ENDPOINT` | The same storage as clients reach it. Links carry this address |
| `S3_QUARANTINE_BUCKET`, `S3_DOCUMENTS_BUCKET` | The two buckets |
| `S3_CREATE_BUCKETS` | `true` makes the buckets at start. Only on a developer's machine |

## Object storage

Set up by operations, outside development:

- Two private buckets, quarantine and documents, which this service's key may read, write and delete in.
- Cross-origin rules (CORS) that let the web app `PUT` to quarantine and `GET` from documents.
- A rule that deletes anything in quarantine after a few days, as a second net.

## Run it

Copy `.env.example` to `.env` first.

- `make dev`: start the local dependencies (`compose.dev.yml`) and run the service
- `make test`: tests (Docker must be running for Testcontainers)
- `make lint`: formatting check (`./gradlew spotlessApply` fixes it)
- `make build`: compile, test and package; `make image` builds the container

## Layout

`src/main/java/org/bibliotheca/files/` has the layers `api`, `application`, `domain`, `infrastructure` and `config` (docs/PROJECT_STRUCTURE.md). Migrations: `src/main/resources/db/migration/`.

## Before the first deploy

The checklist in [docs/SERVICES.md](../../docs/SERVICES.md#per-service-checklist): contracts, migrations, outbox and processed-events tables, probes and metrics, telemetry, Helm values, CI, dashboards and alerts, and a runbook in `docs/runbooks/`.
