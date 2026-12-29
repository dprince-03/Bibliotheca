# 0023. A person's email address is kept only in auth

- Status: Accepted
- Date: 2026-12-29

## Context

`auth` stores the address people sign in with. Other services need it too: `notification` writes to people about loans, holds and sign-ins, long after sign-up. Events carry only IDs (CLAUDE.md, rule 7), so the address cannot travel in `auth.account.registered.v1`. Every copy of an address must also be changed when the person changes it and erased when they delete their account (ACC-07).

## Decision

Chosen by the project owner on 2026-12-29.

- The address is stored only in `auth`. `users` does not keep it.
- `notification` asks `auth` for it when it sends a message, through an internal call made service to service (built in `feat/s1-notification`; the path is proposed there). Messages that carry a secret link already include the address in `auth`'s call to `notification` (ADR 0022).
- No other service asks for it. A service that needs to reach a person asks `notification` to.

## Consequences

- One copy to change and to erase. Deleting the credentials in `auth` removes the address everywhere.
- `notification` depends on `auth` being up to send email. Its queues retry, so a short outage delays messages and loses none.
- `auth` gets an internal read endpoint, which needs service-to-service authentication (mutual TLS and a service token, docs/API.md) before staging, as ADR 0022 does.

## Alternatives considered

- A copy in `users`, set at sign-up by the client: reads without calling `auth`, but two copies to keep in step, and a client could give `users` an address `auth` never verified.
- The address in the registration event: simplest, but it breaks rule 7, and Kafka would keep it for days, where no deletion reaches it.
