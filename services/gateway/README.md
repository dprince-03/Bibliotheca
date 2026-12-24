# gateway

The public entry point: Envoy configuration, not code (ADR 0016, proposed). Ships in release 1.

| | |
| --- | --- |
| Owns | Routing, rate limits, JWT check, CORS, trace start |
| Store | Redis (rate limits) |
| Language | Envoy configuration |

## What `envoy.yaml` does now

- Routes each `/v1/<resource>` to the owning service from [docs/SERVICES.md](../../docs/SERVICES.md), with the 2-second default timeout.
- Rejects invalid JWTs early using `auth`'s key set; requests without a token pass, because public endpoints need none. Every service checks the token again.
- Starts the trace and drops `traceparent` from public clients; sends spans to the OpenTelemetry Collector.
- Answers `/healthz` and `/readyz` itself.

## Not done yet

- Rate limits per account and per tenant (Envoy's rate-limit service with Redis).
- CORS: the allowed origins depend on the domains, which are not chosen.
- The `auth` key set path (`/v1/jwks` is a placeholder) and the token audience.
- The admin gateway: a separate configuration on the admin domain, behind an IP allowlist or VPN.

## Resource names claimed by two services

`docs/SERVICES.md` gives these resources to two services. They are routed to the first for now; open question 27 in `docs/OPEN_QUESTIONS.md`.

| Path | Routed to | Also claimed by |
| --- | --- | --- |
| `/v1/sessions` | auth | reading |
| `/v1/devices` | auth | notification |
| `/v1/exports` | users | notes |
| `/v1/imports` | books | classroom |
| `/v1/reports` | support | classroom |

## Run it

- `make lint`: validate the configuration with Envoy itself
- `make dev`: run it locally on port 8080
