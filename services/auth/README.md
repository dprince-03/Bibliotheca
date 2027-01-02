# auth

Proves who a person is: credentials, sessions, tokens and two-step sign-in. Slice 1 is being built on `feat/s1-auth`, one piece at a time (docs/BUILD_PLAN.md).

## What it does so far

- **Signing keys** (ADR 0021): RS256 keys that sign access tokens. Each signs for 90 days. A new key is in the key set a day before it signs, and the old one stays a day after. Every replica checks hourly; a PostgreSQL advisory lock lets only one change keys at a time. Private keys are stored sealed with AES-256-GCM under `AUTH_MASTER_KEY`.
- **`GET /v1/jwks`**: the public keys, for the gateway and every service. Public, cached 5 minutes.
- **Sign-up** (`POST /v1/accounts`, ACC-01): checks the address and the password (10 to 128 characters, not in a known breach), stores an Argon2id hash, publishes `auth.account.registered.v1`, and sends a verification link. A taken address gets the same 202 and its owner an email.
- **Email verification** (`POST /v1/email-verifications`, `POST /v1/email-verification-links`): a link works once, for 24 hours; a new one replaces the old.
- **Sign-in** (`POST /v1/sessions`): a 10-minute access token (`sub`, `sid`, `email_verified`, `amr`) and a refresh token, and `auth.session.started.v1`. A wrong password and an unknown address get the same 401. Ten failures for one address in 15 minutes lock it for 15 minutes; the owner is told.
- **Two-step sign-in** (`/v1/mfa`, ACC-03, ACC-04): an authenticator app (RFC 6238) and ten backup codes. With it on, sign-in answers 202 with a 5-minute challenge, finished at `POST /v1/sessions/two-step`; tokens then carry `amr: [pwd, otp, mfa]`. Starting set-up asks for the password again. Ten wrong codes or passwords in 15 minutes lock them for the account for 15 minutes. Changes go to audit.
- **Remember this device**: a two-step sign-in with `remember_device` answers with a `device_token`. Sent at the next sign-in, it skips the code for 30 days. Never for someone with a role in an organisation.
- **Password reset** (`POST /v1/password-reset-links`, `POST /v1/password-resets`, ACC-05): a 30-minute link that works once. A reset ends every session and tells the owner.
- **Sessions and devices** (`GET /v1/sessions`, `DELETE /v1/sessions/{id}`, `POST /v1/sessions/others/removals`, ACC-06): the sessions that still work, with the device name the app sent at sign-in.
- **Account switcher** (`GET /v1/me/roles`, `PUT /v1/sessions/current/tenant`, ACC-10): roles come from `users.role.granted.v1` and `revoked.v1`. A session that passed two-step sign-in can act for a tenant; its tokens then carry `tenant_id` and `roles`.
- **Limits:** at most 3 emails of each type to an account in 30 minutes. Password hashing uses at most a quarter of the heap; past that, requests get 503 `TOO_BUSY` after a second.
- **Refresh** (`POST /v1/tokens`): a refresh token works once; a second use ends the session. Sessions end after 30 days unused or 90 days in all.
- **Sign-out** (`DELETE /v1/sessions/current`).
- **Account status** from `users`: `users.account.suspended.v1` ends every session and refuses sign-in; `users.account.deleted.v1` erases the credentials and sessions, so the address can sign up again.
- **Messages with links** go to `notification` (ADR 0022). `auth` calls it in the background with a one-minute service token it signs itself, so an answer never takes longer for an address that has an account. With `AUTH_DEV_MAILBOX=true` nothing is sent, and `GET /v1/dev/mailbox?email=` shows the last link.
- **Service tokens** (`POST /v1/internal/service-tokens`, ADR 0024): another service sends its name and secret, and gets a one-minute token for one service on its list.
- **Addresses** (`GET /v1/internal/accounts/{id}/email-address`, ADR 0023): for `notification` only, with a service token.
- **Its own token check**: `auth` checks tokens against its keys in memory, with the platform library's rules and its own issuer.

## Settings

| Variable | What it is |
| --- | --- |
| `DATABASE_URL`, `DATABASE_USER`, `DATABASE_PASSWORD` | Its PostgreSQL database |
| `AUTH_MASTER_KEY` | 32 random bytes, base64 (`openssl rand -base64 32`). Encrypts the keys and secrets `auth` stores. Required: the service won't start without it. Keep it apart from database backups, and back it up: losing it loses every stored secret |
| `TOKEN_ISSUER` | The `iss` of every token it signs |
| `TOKEN_AUDIENCE` | The audience of the tokens it signs and accepts |
| `KAFKA_BOOTSTRAP_SERVERS` | Kafka, for the outbox |
| `WEB_URL` | The web app, for the links in emails |
| `BREACHED_PASSWORDS_URL` | Have I Been Pwned's range API (the default) |
| `NOTIFICATION_URL` | The `notification` service, which sends the messages |
| `SERVICE_NOTIFICATION_SECRET_SHA256` | The hash of `notification`'s `SERVICE_SECRET`: `printf %s "$SERVICE_SECRET" \| sha256sum`. Two with a comma while one replaces the other |
| `SERVICE_LIBRARY_SECRET_SHA256`, `SERVICE_FILES_SECRET_SHA256`, `SERVICE_BORROW_SECRET_SHA256` | The same for `library`, `files` and `borrow`. Left empty, that service gets no token |
| `AUTH_DEV_MAILBOX` | `true` only on a developer's machine |

| | |
| --- | --- |
| Owns | Credentials, sessions, tokens, two-step sign-in, pupil QR and picture-password sign-in |
| Store | PostgreSQL |
| Language | Java, Spring Boot |
| Ships in | release 1 |

The full description, its REST resources and its events are in [docs/SERVICES.md](../../docs/SERVICES.md). Contracts: `contracts/openapi/auth/v1.yaml` and `contracts/proto/bibliotheca/auth/v1/`.

## Run it

Copy `.env.example` to `.env` first.

- `make dev`: start the local dependencies (`compose.dev.yml`) and run the service
- `make test`: tests (Docker must be running for Testcontainers)
- `make lint`: formatting check (`./gradlew spotlessApply` fixes it)
- `make build`: compile, test and package; `make image` builds the container

## Layout

`src/main/java/org/bibliotheca/auth/` has the layers `api`, `application`, `domain`, `infrastructure` and `config` (docs/PROJECT_STRUCTURE.md). Migrations: `src/main/resources/db/migration/`.

## Before the first deploy

The checklist in [docs/SERVICES.md](../../docs/SERVICES.md#per-service-checklist): contracts, migrations, outbox and processed-events tables, probes and metrics, telemetry, Helm values, CI, dashboards and alerts, and a runbook in `docs/runbooks/`.
