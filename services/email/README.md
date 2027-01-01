# email

Sends the emails `notification` asks for, and keeps a delivery history (slice 1).

- **Two queues**, `email.send.requested.v1.urgent` and `.bulk`, with separate workers, so bulk email never holds up a password reset (NTF-03).
- **Sent once.** The job's event ID is the row in `deliveries`. The provider gets it too, as `Resend-Idempotency-Key`, for a crash between sending and recording.
- **Tried again** after 30 s, 2 min, 10 min, 1 h and 6 h if the mail server is down or busy. Then, or at once if trying again can't help, the email is marked failed, `email.delivery.failed.v1` is published and the job goes to the queue's `.dlq` ([runbook](../../docs/runbooks/dead-letter-queue.md)). A job whose address is refused is dropped instead.
- **Words** are in `src/main/resources/templates/<language>/<template>.txt`, one plain file per email: subject first, `[Label]` for the button, and `{tenant_name}` or `{role}` for a value in the job. `role.<code>.txt` holds the words for a role. The text and HTML versions both come from it. A missing language falls back to English.
- **Erasure** on `users.account.deleted.v1`; every row goes after 90 days.
- Never logs or stores an address, the words or a link.

Sends over SMTP: Resend in real environments, Mailpit on your machine (read the emails at http://127.0.0.1:8025).

Settings (environment variables): `DATABASE_URL`, `DATABASE_USER`, `DATABASE_PASSWORD`, `KAFKA_BOOTSTRAP_SERVERS`, `RABBITMQ_HOST`, `RABBITMQ_PORT`, `RABBITMQ_USER`, `RABBITMQ_PASSWORD`, `EMAIL_FROM`, `SMTP_HOST`, `SMTP_PORT`, `SMTP_USER`, `SMTP_PASSWORD` and `SMTP_TLS`. For Resend: `smtp.resend.com`, port 465, user `resend`, an API key as the password, and `SMTP_TLS=true`. The service won't start with a password and no TLS.

Metrics: `email_deliveries_total` (by template and outcome), `email_jobs_dead_total` (alert on any) and `email_events_rejected_total`.

| | |
| --- | --- |
| Owns | Sending email and delivery history |
| Store | PostgreSQL |
| Language | Java, Spring Boot |
| Ships in | release 1 |

The full description, its REST resources and its events are in [docs/SERVICES.md](../../docs/SERVICES.md). Contracts: `contracts/openapi/email/v1.yaml` and `contracts/proto/bibliotheca/email/v1/`.

## Run it

Copy `.env.example` to `.env` first.

- `make dev`: start the local dependencies (`compose.dev.yml`) and run the service
- `make test`: tests (Docker must be running for Testcontainers)
- `make lint`: formatting check (`./gradlew spotlessApply` fixes it)
- `make build`: compile, test and package; `make image` builds the container

## Layout

`src/main/java/org/bibliotheca/email/` has the layers `api`, `application`, `domain`, `infrastructure` and `config` (docs/PROJECT_STRUCTURE.md). Migrations: `src/main/resources/db/migration/`.

## Before the first deploy

The checklist in [docs/SERVICES.md](../../docs/SERVICES.md#per-service-checklist): contracts, migrations, outbox and processed-events tables, probes and metrics, telemetry, Helm values, CI, dashboards and alerts, and a runbook in `docs/runbooks/`.
