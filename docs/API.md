# API

Rules every REST API follows. Specs live in `contracts/openapi/<service>/v1.yaml` (OpenAPI 3.1). Clients call services through the gateway; services call each other directly with service authentication.

## URLs and versions (decided: versioned; format proposed)

- Base: `https://api.<domain>/v1/<resource>`; the gateway routes by resource to the owning service.
- Version in the path: `/v1/loans`. A new version only for a breaking change.
- Resources are plural nouns in kebab-case: `/v1/membership-plans`, `/v1/classes/{id}/assignments`.
- Actions that aren't plain create, read, update or delete use a sub-resource: `POST /v1/loans/{id}/renewals`.
- The signed-in person's own data: `/v1/me/...` (`/v1/me/loans`, `/v1/me/school`).

## Methods and status codes

| Use | Method | Success |
| --- | --- | --- |
| Read one or many | GET | 200 |
| Create | POST | 201 with `Location` |
| Replace | PUT | 200 |
| Change some fields | PATCH (JSON Merge Patch) | 200 |
| Remove or cancel | DELETE | 204 |
| Accepted for background work | POST | 202 with a status URL |
| A request whose answer must not show whether an account exists (sign-up, verification and reset links) | POST | 202 with no body; an email tells the person the outcome (proposed 2026-12-29) |

| Error | Code |
| --- | --- |
| Invalid input | 400 |
| Not signed in | 401 |
| Not allowed | 403 |
| Not found, or not visible to you | 404 |
| Conflict (state or version) | 409 |
| Precondition failed (`If-Match` mismatch) | 412 |
| A change that needs `If-Match` came without it | 428 (proposed 2027-01-01) |
| Business rule refused | 422 |
| Rate limited | 429 with `Retry-After` |
| Body over 256 KB | 413, from the gateway. Uploads go to object storage (proposed 2027-01-01) |
| Service too busy for costly work, such as checking a password | 503 `TOO_BUSY` (proposed 2027-01-01) |
| Server or dependency failure | 500, 502, 503, 504 |

## Errors (proposed): RFC 9457 problem details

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

- `code` is stable and machine-readable; clients map it to translated text.
- Errors the gateway makes itself (bad token, no route, rate limited, service down) use `"type": "about:blank"` and carry `requestId` in place of `traceId`, because Envoy cannot read the trace ID when it builds them. The same ID is in the `X-Request-Id` response header and in the gateway's access log next to the trace ID (proposed).
- `NOT_ALLOWED_HERE` (403) comes from a gateway: platform staff's token on the public one, or anyone else on the admin one (proposed, ADR 0026).
- Never put personal data or internal details in errors.

## Pagination, filtering, sorting

- Cursor pagination: `?limit=50&cursor=…`; responses include `next_cursor` (null at the end). Maximum `limit` is 200.
- Filters as query parameters: `?status=active&branch_id=…`.
- Sorting: `?sort=-created_at,title`.

## Idempotency

- `Idempotency-Key` header (a UUID) is **required** on payment, order, refund, loan and return requests, and accepted on all POSTs.
- The server keeps the key for 24 hours with the ID of what the request made. A repeat makes nothing new and answers with that same thing, as it is now (proposed 2027-01-02). The same key with a different request is 422 `IDEMPOTENCY_KEY_REUSED`.

## Concurrency

- Rows people edit return an `ETag`; updates send `If-Match`. A mismatch returns 412.

## JSON style

- Field names in `snake_case`.
- Times in RFC 3339 UTC: `2027-03-14T09:30:00Z`.
- Money: `{"amount_minor": 110000, "currency": "NGN"}`. Never a decimal number.
- IDs are strings (UUIDv7).
- Absent and `null` mean different things in PATCH: absent leaves a field alone, `null` clears it.

## Authentication

- Clients send `Authorization: Bearer <access token>` (10-minute JWT from `auth`).
- The key set that checks tokens is `GET /v1/jwks` on `auth`: public, cached for 5 minutes (proposed 2026-12-29).
- Access tokens also carry `sid` (the session), `email_verified`, and `amr` (how the person proved who they are: `pwd`, plus `otp` and `mfa` after two-step sign-in, RFC 8176), plus `iss`, `aud`, `iat`, `exp` and `jti` (proposed 2026-12-29).
- Sign-in is `POST /v1/sessions`, a refresh is `POST /v1/tokens`, and sign-out is `DELETE /v1/sessions/current`, all on `auth` (proposed 2026-12-29).
- The gateway validates the token (signature, expiry, and `aud` is `bibliotheca`) and forwards verified claims; each service validates again (signature, audience, expiry) and checks role and ownership.
- The tenant is carried in the `tenant_id` claim (decided 2026-12-25). Staff tokens have it; reader tokens do not. The account is the standard `sub` claim.
- Roles are a list of strings in the `roles` claim, such as `audit.read` (proposed 2026-12-26). `auth` issues it from slice 1: the person's roles in the token's `tenant_id`, and an empty list for a reader. A session switches tenant with `PUT /v1/sessions/current/tenant`, and each refresh reads the roles again (proposed 2026-12-29). `GET /v1/audit-events` needs `audit.read`.
- The gateway forwards `sub` as `x-account-id` and `tenant_id` as `x-tenant-id`, and removes those headers when a client sends them (proposed header names).
- Service-to-service calls use mutual TLS inside the cluster plus a service token with its own audience. They go to `/v1/internal/**`, which the gateway never routes. The token is signed with `auth`'s keys; its `aud` is the called service and its `sub` the caller, such as `auth`. The platform library checks both against a list, and closes internal paths in a service that names no callers (proposed 2027-01-01). A service other than `auth` gets its token from `POST /v1/internal/service-tokens` with its own secret (ADR 0024, decided 2027-01-01).
- Public read-only endpoints (search, book, author and library pages) need no token and are cached.

## Rate limits

Per account and per tenant at the gateway. Requests without a token are limited per IP address: 600 a minute (decided 2026-12-25).

- Responses include `X-RateLimit-Limit`, `X-RateLimit-Remaining` and `X-RateLimit-Reset`, the names Envoy sends (decided 2026-12-25). A 429 also carries `Retry-After`.
- If the rate-limit service is down, requests are let through, so the platform stays up (decided 2026-12-25). An alert fires instead.
- Defaults (proposed): 600 requests a minute per account; desk endpoints 1,200; imports and exports limited per tenant.

## Deprecation (proposed)

- An old version keeps working for at least 6 months after the new one ships.
- Responses on a deprecated version carry `Deprecation` and `Sunset` headers, and a `Link` to the migration note.
- The gateway logs who still calls deprecated versions.

## Public API and webhooks (B4)

- Library API keys from `integrations`, scoped by permission and tenant, sent as `Authorization: Bearer <key>`.
- Webhooks are signed with HMAC-SHA256 over the timestamp and body (`Bibliotheca-Signature` header), retried with backoff for 24 hours, and logged.
- The public API is a documented subset of `/v1`, generated from the same OpenAPI specs.

## Example: lend a copy at the desk

```http
POST /v1/loans
Authorization: Bearer eyJ…
Idempotency-Key: 0193b0a2-7c1e-7d2a-9f10-5c3e8a1b2c4d
Content-Type: application/json

{"card_token": "mc_…", "copy_barcode": "LIB-000123", "branch_id": "0193b…"}
```

```http
HTTP/1.1 201 Created
Location: /v1/loans/0193b0a3-…

{"id": "0193b0a3-…", "copy_id": "…", "due_at": "2027-03-28T23:59:59Z", "renewals_left": 2}
```
