# notification

Decides who is told, on which channel and when.

- **Messages from `auth`** (`POST /v1/internal/account-messages`, ADR 0022): verify email, already registered, sign-in locked, reset password, password changed. Queued for the `email` service as urgent; 202 only once RabbitMQ has the job. Takes a service token from `auth` and nothing else.
- **Invitations from `library`** (`POST /v1/internal/invitation-messages`, ADR 0022): a staff invitation with its secret link, by email only, because the address may have no account. Takes `library`'s service token and nothing else.
- **Inbox** (`GET /v1/inbox`, `PATCH /v1/inbox/{id}`, `POST /v1/inbox/reads`): in-app messages, kept 90 days. Each holds a type and IDs; the client writes the words and opens the right screen (NTF-04).
- **New sign-in**, from `auth.session.started.v1`: in the app, and by email if the address is verified. It asks `auth` for the address each time (ADR 0023), with a service token it gets for its own secret (ADR 0024). If `auth` is down, the event is tried again.
- **The answer to a registration**, from `library.application.decided.v1`: the same way, to whoever registered.
- **Preferences** (`GET`/`PATCH /v1/preferences`, NTF-02): push and email on or off for optional messages, and quiet hours in the person's time zone. Required messages and the in-app list can't be turned off. Quiet hours hold push only, because nothing else makes a sound. No message uses push yet (slice 5), so nothing waits for them so far.
- **Push devices** (`GET /v1/devices`, `PUT`/`DELETE /v1/devices/{id}`): the app registers after sign-in and at each start, and removes itself at sign-out. A device belongs to whoever registered last. Sending push comes in slice 5.
- **Erasure** on `users.account.deleted.v1`: everything about the person goes.
- Handling an event twice changes nothing (a unique index on the event ID), so there is no processed-events collection.

Settings (environment variables): `MONGODB_URI`, `KAFKA_BOOTSTRAP_SERVERS`, `RABBITMQ_HOST`, `RABBITMQ_PORT`, `RABBITMQ_USER`, `RABBITMQ_PASSWORD`, `TOKEN_JWKS_URI`, `TOKEN_AUDIENCE`, `TOKEN_ISSUER`, `AUTH_URL`, and `SERVICE_SECRET` (`openssl rand -base64 32`; the service won't start without it, and `auth` needs its hash).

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
