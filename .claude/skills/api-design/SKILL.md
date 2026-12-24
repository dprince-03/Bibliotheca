---
name: api-design
description: Design and document Bibliotheca REST APIs and their contracts — resources under /v1, status codes, RFC 9457 problem details, cursor pagination, filtering and sorting, Idempotency-Key, ETag and If-Match, rate-limit headers, deprecation, service-to-service calls, the B4 public API and signed webhooks, and OpenAPI 3.1 specs in contracts/ (with Protobuf events and jobs). Use this skill whenever the user designs endpoints, writes or reviews an OpenAPI spec, defines request or response formats, versions an API or event, or connects a client to a service.
---

# API design

**Authority:** `docs/API.md` (REST rules) and `docs/EVENTS_AND_JOBS.md` (events and jobs) win over this skill. Every endpoint should look like one person designed it. Where `docs/API.md` marks a rule as proposed or says nothing, propose and ask; don't settle it silently.

## Contracts first (decided: versioned contracts)

- REST: OpenAPI 3.1 in `contracts/openapi/<service>/v1.yaml`. Template: `assets/openapi-template.yaml`.
- Events and jobs: Protobuf in `contracts/proto/bibliotheca/<service>/v1/` (proposed), with the common envelope (`event_id`, `occurred_at`, `producer`, `tenant_id`, `traceparent`).
- A contract change is its own pull request, merged before the code that uses it. CI runs `buf lint`, `buf breaking` and an OpenAPI diff.
- Clients are generated from the specs (JavaScript for the Next.js apps, Ktor for mobile, Java for service-to-service). Contracts stay language-neutral.

## Resources and URLs

- `https://api.<domain>/v1/<resource>`; the gateway routes by resource to the owning service (`docs/SERVICES.md`).
- Plural nouns in kebab-case: `/v1/membership-plans`, `/v1/classes/{id}/assignments`. Nest one level for ownership.
- Actions as sub-resources: `POST /v1/loans/{id}/renewals`, `POST /v1/sessions/switch`.
- The signed-in person's own data: `/v1/me/...` (`/v1/me/loans`, `/v1/me/school`).
- JSON fields `snake_case`. IDs are UUIDv7 strings. Times RFC 3339 UTC. Money `{"amount_minor": 110000, "currency": "…"}`, never a decimal.
- In PATCH (JSON Merge Patch), an absent field is left alone and `null` clears it.

## Methods and status codes

| Use | Method | Success |
| --- | --- | --- |
| Read | GET | 200 |
| Create | POST | 201 with `Location` |
| Replace | PUT | 200 |
| Change some fields | PATCH | 200 |
| Remove or cancel | DELETE | 204 |
| Background work | POST | 202 with a status URL |

| Error | Code |
| --- | --- |
| Invalid input | 400 |
| Not signed in | 401 |
| Not allowed | 403 |
| Not found, or not visible to you (other tenant, not yours) | 404 |
| Conflict (state or version) | 409 |
| `If-Match` mismatch | 412 |
| Business rule refused (loan limit reached, renewal refused) | 422 |
| Rate limited | 429 with `Retry-After` |
| Server or dependency failure | 500, 502, 503, 504 |

## Errors: RFC 9457 problem details (proposed)

```json
{
  "type": "https://docs.<domain>/errors/loan-limit-reached",
  "title": "Loan limit reached",
  "status": 422,
  "detail": "This member already has 5 books on loan.",
  "instance": "/v1/loans",
  "code": "LOAN_LIMIT_REACHED",
  "traceId": "4bf92f3577b34da6a3ce929d0e0e4736"
}
```

`code` is stable; clients map it to translated text. No personal data or internal details in errors. There is no `{ "data": … }` or `{ "error": … }` envelope.

## Lists

- Cursor pagination: `?limit=50&cursor=…`, maximum `limit` 200; responses include `next_cursor` (null at the end). No offset pagination.
- Filters as query parameters (`?status=active&branch_id=…`); sorting `?sort=-created_at,title` from an allow-list.
- The exact shape of a list body is not written in `docs/API.md` yet. Propose one and get it agreed before the first spec.

## Reliability

- `Idempotency-Key` (UUID) **required** on payment, order, refund, loan and return requests; accepted on every POST. Stored with the response for 24 hours.
- `ETag` on rows people edit; updates send `If-Match`.
- Rate limits per account and per tenant at the gateway, with `RateLimit-Limit`, `RateLimit-Remaining`, `RateLimit-Reset`.

## Authentication

- Clients send `Authorization: Bearer <access token>` (10-minute JWT from `auth`). The gateway checks it and every service checks it again, plus role and ownership.
- Staff and school tokens are scoped to one tenant; reader tokens carry no tenant.
- Service to service: mutual TLS plus a service token with its own audience.
- Public read-only endpoints (search; book, author and library pages) need no token and are cached.

## Versioning and deprecation

- A new version (`/v2`, `.v2`) only for a breaking change: removing or renaming a field, changing a type or meaning, adding a required input.
- The old version keeps working at least 6 months; responses carry `Deprecation`, `Sunset` and a `Link` to the migration note.
- Protobuf: never reuse a field number; removed fields become `reserved`; publish `.v2` alongside `.v1` until every listener moves.

## Public API and webhooks (B4, `integrations`)

- Library API keys scoped by permission and tenant, sent as `Authorization: Bearer <key>`; a documented subset of `/v1` generated from the same specs.
- Webhooks signed with HMAC-SHA256 over the timestamp and body in a `Bibliotheca-Signature` header, retried with backoff for 24 hours, and logged.

## Not used

GraphQL and public gRPC are not part of the plan.

## Review checklist

- [ ] Owning service clear; path under `/v1`, kebab-case plural nouns
- [ ] Correct methods and codes; 404 for not-yours
- [ ] Problem details with a stable `code`
- [ ] Cursor pagination with `limit` at most 200
- [ ] Authentication, role and ownership defined per operation
- [ ] `Idempotency-Key` where required; `ETag` on editable rows
- [ ] Money, IDs and times in the project formats; `snake_case` fields
- [ ] No personal data where it isn't needed; never in errors
- [ ] Spec in `contracts/` changed first; no breaking change without a new version
