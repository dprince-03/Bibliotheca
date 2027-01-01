# gateway

The public entry point: Envoy configuration, not code (ADR 0016, proposed). Ships in release 1.

| | |
| --- | --- |
| Owns | Routing, rate limits, JWT check, CORS, trace start |
| Store | Redis (rate-limit counters, through Envoy's rate-limit service) |
| Language | Envoy configuration; tests in Go |

## What `envoy.yaml` does

- **Routing:** each `/v1/<resource>` goes to the service that owns it in [docs/SERVICES.md](../../docs/SERVICES.md), with a 2-second timeout.
- **Tokens:** a bad, expired or wrongly signed token is refused with 401. So is one not made for clients: `aud` must be `bibliotheca`, which keeps out the tokens services use among themselves (ADR 0024). `auth`'s key set is read from `/v1/jwks` and kept for 5 minutes. A request with no token passes, because public endpoints need none. Every service checks the token again, so the token is passed on.
- **Verified claims:** `sub` is forwarded as `x-account-id` and `tenant_id` as `x-tenant-id` ([docs/API.md](../../docs/API.md)). Copies sent by a client are removed before anything else runs.
- **Traces:** `traceparent`, `tracestate` and `baggage` from clients are removed before tracing starts, so the gateway always starts a new trace. Spans go to the OpenTelemetry Collector.
- **Rate limits:** 600 requests a minute per account, or per IP address without a token. Counted by Envoy's rate-limit service in Redis; the limits are in `ratelimit/config.yaml`. Responses carry `X-RateLimit-*` headers, and a 429 carries `Retry-After`. If the rate-limit service is down, requests are let through.
- **Paths and bodies:** `..` and `//` are resolved before routing. A path with an encoded slash, a semicolon, a control character or an encoded percent sign gets 400. Envoy refuses some of these before it makes a `requestId`, so that field can be empty. A body over 256 KB gets 413.
- **Errors:** errors the gateway makes itself (400, 401, 404, 413, 429, 502, 503, 504) are RFC 9457 problem details with a stable `code` and the `requestId`. Errors from services pass through unchanged.
- **Access log:** one JSON line per request with the trace ID, request ID, method, path without the query string, status, time and upstream. No IP address, user agent or query string.
- **Health:** answers `/healthz` and `/readyz` itself.

## The admin gateway

`admin.yaml` is a second gateway, run from the same image as its own deployment (`gateway-admin`), for platform staff (ADR 0017, ADR 0026). It does what the public one does, and:

- lets in only the addresses in `/etc/envoy/admin/addresses.yaml`. Anyone else gets 403, except for the health checks. Without the file it does not start;
- routes only signing in, `/v1/role-grants`, `/v1/applications`, `/v1/files` and `/v1/audit-events`;
- past sign-in, lets through only a token for the platform's own organisation.

The public gateway refuses that token, except on `/v1/sessions`, `/v1/tokens` and `/v1/me/roles`.

Envoy files cannot include one another, so the parts both share are copies. Change both; a test compares them. Set the trusted proxies (below) before putting a load balancer in front, or every caller is refused.

## Files

| File | What it is |
| --- | --- |
| `envoy.yaml` | The gateway configuration, copied into the image |
| `admin.yaml` | The admin gateway, also in the image |
| `admin-addresses.yaml` | Who may call it in local work: private networks. Other environments mount their own |
| `ratelimit/config.yaml` | Limits for the rate-limit service |
| `compose.test.yml` | Envoy, the rate-limit service, Redis and a stub `search` service, for the tests |
| `compose.dev.yml` | The same without the stubs, for `make dev` |
| `test/` | Go tests; the test process also plays `auth` and serves the key set |

## Run it

- `make lint`: validate the configuration with Envoy, and format and vet the test code.
- `make test`: run the tests in `test/` against a real Envoy, rate-limit service and Redis. Needs only Docker. They check routing, the new trace, forged and verified claim headers, bad tokens, service tokens, internal paths, problem details, both rate limits, and that requests still pass with the rate-limit service stopped.
- `make dev`: run the gateway on port 8080 and the admin gateway on 8081.

## Not done yet

- **CORS:** the allowed origins depend on the domains, which are not chosen.
- **Token issuer:** `iss` is not checked, because it will hold the domain. Only `auth`'s keys are trusted, so a token from anyone else is refused already.
- **Trusted proxies:** `xff_num_trusted_hops` is 0. Set it per environment once the load balancer is chosen, or every signed-out visitor shares one rate limit.
- **Per-tenant limits:** the tenant is sent to the rate-limit service, but no limit is set yet. Imports and exports get theirs when they exist.
- **Deploying the rate-limit service and Redis** to staging and production: with the provider. The local cluster runs them (`deploy/local`).
- **The admin gateway's addresses and domain:** neither is chosen. Staging and production start closed.

## Resource names claimed by two services

`docs/SERVICES.md` gives these resources to two services. They are routed to the first for now; open question 27 in `docs/OPEN_QUESTIONS.md`.

| Path | Routed to | Also claimed by |
| --- | --- | --- |
| `/v1/sessions` | auth | reading |
| `/v1/exports` | users | notes |
| `/v1/imports` | books | classroom |
| `/v1/reports` | support | classroom |
