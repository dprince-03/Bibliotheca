# library

Libraries and schools: registering them, deciding, and what their staff manage (slice 2). Every call as a workflow: [docs/workflows/library.md](../../docs/workflows/library.md).

- **Applications** (LIB-01, LIB-02): a draft, sent for review, then approved, rejected or sent back by platform staff with the `library.review` role.
- **Libraries nearby** (`GET /v1/tenants`): public. Schools are never listed.
- **Branches** and **loan rules** (LIB-07, LIB-08): for the organisation in the token, never one in the request.
- **Plans** (LIB-03, LIB-04): only the free one until payments are built.
- **Other services** read an organisation, its loan rules, plan and branches at `/v1/internal/tenants/{id}`. `search` hears `library.tenant.changed.v1`.
- **Staff invitations** (ACC-09): a link that works once, for 7 days.

Not built: when a plan lapses (LIB-06), active-member counts (LIB-05) and custom roles (LIB-09).

## Settings

| Variable | For |
| --- | --- |
| `DATABASE_URL`, `DATABASE_USER`, `DATABASE_PASSWORD` | PostgreSQL. The user must not be a superuser: superusers skip row-level security. PostGIS must be added to the database first, by one |
| `KAFKA_BOOTSTRAP_SERVERS` | Events |
| `TOKEN_JWKS_URI`, `TOKEN_AUDIENCE`, `TOKEN_ISSUER` | The token check |
| `WEB_URL` | Where invitation links open |
| `AUTH_URL`, `NOTIFICATION_URL`, `FILES_URL` | A service token, sending invitations, and registration documents |
| `SERVICE_SECRET` | This service's own (ADR 0024). Without it, inviting staff and sending an application answer 503 |

| | |
| --- | --- |
| Owns | Tenants of type library and school, branches, verification, platform plans, active-member counts |
| Store | PostgreSQL with PostGIS |
| Language | Java, Spring Boot |
| Ships in | release 1 |

The full description, its REST resources and its events are in [docs/SERVICES.md](../../docs/SERVICES.md). Contracts: `contracts/openapi/library/v1.yaml` and `contracts/proto/bibliotheca/library/v1/`.

## Run it

Copy `.env.example` to `.env` first.

- `make dev`: start the local dependencies (`compose.dev.yml`) and run the service
- `make test`: tests (Docker must be running for Testcontainers)
- `make lint`: formatting check (`./gradlew spotlessApply` fixes it)
- `make build`: compile, test and package; `make image` builds the container

## Layout

`src/main/java/org/bibliotheca/library/` has the layers `api`, `application`, `domain`, `infrastructure` and `config` (docs/PROJECT_STRUCTURE.md). Migrations: `src/main/resources/db/migration/`.

## Before the first deploy

The checklist in [docs/SERVICES.md](../../docs/SERVICES.md#per-service-checklist): contracts, migrations, outbox and processed-events tables, probes and metrics, telemetry, Helm values, CI, dashboards and alerts, and a runbook in `docs/runbooks/`.
