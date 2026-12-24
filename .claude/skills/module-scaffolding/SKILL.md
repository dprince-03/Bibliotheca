---
name: module-scaffolding
description: Build a complete new feature end to end in Bibliotheca — a Java and Spring Boot resource or use case inside a service (contract, Flyway migration, domain, application service, controller, outbox events, tests) or a feature in a JavaScript Next.js client — following the project's layers, tenancy and contract-first rules. Use this skill whenever the user asks to add a module, feature, resource, endpoint, use case or CRUD, "create an API for X", "scaffold" or "build the backend for X", even if they mention only one layer.
---

# Module scaffolding

Build a feature as a complete vertical slice so nothing is forgotten: contract, validation, authorisation, tenant scoping, events, tests and docs.

**Planning phase:** `services/`, `clients/` and `contracts/` are blocked until the owner lifts the block. Until then, produce the design (files, contracts, tables) in the answer or in `docs/`, not in those folders.

## Step 1: the spec (ask only for what's missing)

- Which service owns it (`docs/SERVICES.md`). If no service clearly owns it, stop and ask; don't invent a new service.
- Resource name, fields, types, constraints, statuses and allowed transitions.
- Operations, and who can do each (roles in `docs/DATA_MODEL.md`, `role_grants`).
- Tenant-owned? (Default yes for library, school and author data; a reader's own data spans tenants.)
- Events it publishes or listens to; jobs it queues.
- Release (R1 or a later batch) and the requirement IDs in `docs/REQUIREMENTS_FUNCTIONAL.md`.

State assumptions inline when the user gave enough to proceed.

## Step 2: read the rules

`docs/API.md`, `docs/DATA_MODEL.md`, `docs/EVENTS_AND_JOBS.md`, and the owning service's section of `docs/SERVICES.md`. Once code exists, mirror a well-built resource in the same service.

Templates: `references/spring-service-module.md` (service) and `references/nextjs-feature.md` (client).

## Step 3: build in this order

1. **Contract first**, as its own change: OpenAPI path in `contracts/openapi/<service>/v1.yaml`; Protobuf messages in `contracts/proto/bibliotheca/<service>/v1/` for new events or jobs. `buf lint`, `buf breaking` and the OpenAPI diff must pass.
2. **Flyway migration**: forward-only, safe with the previous version still running (see `database-migrations`).
3. **Domain**: entities, value records and rules in plain Java.
4. **Application service**: the use case, authorisation and ownership checks, one transaction, outbox row for each event.
5. **API**: controller, request and response records, problem-details mapping.
6. **Consumers and workers** for events and jobs, idempotent through `processed_events`.
7. **Tests** (see `testing-standards`).
8. **Docs**: service `README.md`, `PERSONAL_DATA.md` if personal fields were added, and the topic docs and `docs/CHANGELOG.md` if a rule changed.

## Non-negotiables

- [ ] Authentication on every route unless it is a public read-only endpoint
- [ ] Role and ownership checked in the service, not only at the gateway
- [ ] Tenant from the token; `tenant_id` on every tenant-owned row; row-level security on
- [ ] Not-yours returns 404
- [ ] Input validated; unknown fields rejected
- [ ] Response records, never entities
- [ ] Lists use cursor pagination, `limit` at most 200
- [ ] `Idempotency-Key` required on payment, order, refund, loan and return requests
- [ ] `ETag` and `If-Match` on rows people edit
- [ ] Statuses as `text` with a `check` constraint; no soft delete by default
- [ ] Money as `amount_minor` plus `currency`; UUIDv7 IDs; UTC times
- [ ] Events through the outbox, carrying IDs only
- [ ] Sensitive actions recorded in `audit`
- [ ] Tests include: happy path, validation failure, not found, forbidden role, other tenant gets 404, replayed request or event changes nothing

## REST shape (from `docs/API.md`)

| Operation | Method and path | Success |
| --- | --- | --- |
| List | `GET /v1/<plural>?limit=&cursor=&sort=&<filters>` | 200, with `next_cursor` |
| Get | `GET /v1/<plural>/{id}` | 200 |
| Create | `POST /v1/<plural>` | 201 with `Location` |
| Change fields | `PATCH /v1/<plural>/{id}` (JSON Merge Patch, `If-Match`) | 200 |
| Remove or cancel | `DELETE /v1/<plural>/{id}` | 204 |
| Action | `POST /v1/<plural>/{id}/<sub-resource>` (for example `renewals`) | 201 |
| Background work | `POST` | 202 with a status URL |

Errors: RFC 9457 problem details with a stable `code` and `traceId`.

## Finish with a summary

Files created or changed, contracts touched, assumptions, and follow-ups (for example "add a dashboard and alert for the new endpoint's objective").
