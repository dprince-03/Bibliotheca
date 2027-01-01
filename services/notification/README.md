# notification

Decides who is told, on which channel and when (slice 1, being built on `feat/s1-notification`).

- **Messages from `auth`** (`POST /v1/internal/account-messages`, ADR 0022): verify email, already registered, sign-in locked, reset password, password changed. Queued for the `email` service as urgent; 202 only once RabbitMQ has the job. Takes a service token from `auth` and nothing else.

Settings (environment variables): `MONGODB_URI`, `KAFKA_BOOTSTRAP_SERVERS`, `RABBITMQ_HOST`, `RABBITMQ_PORT`, `RABBITMQ_USER`, `RABBITMQ_PASSWORD`, `TOKEN_JWKS_URI`, `TOKEN_AUDIENCE`, `TOKEN_ISSUER`.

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
