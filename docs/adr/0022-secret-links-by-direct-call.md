# 0022. Secret links reach notification by a direct call, not an event

- Status: Accepted
- Date: 2026-12-29

## Context

Email verification and password reset send a link with a secret token. Events carry only IDs (CLAUDE.md, rule 7), and anything in Kafka is kept for days and read by every listener, so the token cannot travel in an event. `notification` decides how people are told and `email` sends; `auth` makes the token.

## Decision

Chosen by the project owner on 2026-12-29 (decision F in docs/BUILD_PLAN.md).

- `auth` calls `notification` directly: `POST /v1/internal/account-messages`, with the account, the message type, the address and the link. `notification` picks the template and queues the email job as urgent.
- The call is made after `auth`'s transaction commits, so no link goes out for work that rolled back. If it fails, the person asks for a new link.
- Events still carry only IDs. `auth.account.registered.v1` is published as well, for `users`.
- Until `notification` is built, `auth` uses a stand-in that logs the account ID only. Locally, a dev mailbox (`GET /v1/dev/mailbox`) shows the last link; no shared environment turns it on.

## Consequences

- The token passes through `notification` and the email job. Both must keep it out of logs, traces and stored history.
- `auth` depends on `notification` being up for these messages. A failure is not retried by `auth`: the person asks again.
- Service-to-service authentication (mutual TLS and a service token, docs/API.md) is needed before this goes to staging.

## Alternatives considered

- `auth` queues the email job itself, with the link: fewer moving parts, but `auth` would need templates and preferences, which are `notification`'s job.
- An event with the token encrypted for `notification`: keeps everything on Kafka, but the token stays in Kafka for days, and the key handling is harder than a call.
- Build `notification` and `email` before `auth`: no stand-in, but nothing could sign up until the third branch of the slice.
