# search

A runnable shell: it starts, answers `/healthz` and `/readyz`, and has one passing test. No business logic yet.

| | |
| --- | --- |
| Owns | Public index of every catalogue |
| Store | Tantivy index |
| Language | Rust |
| Ships in | release 1 |

The full description, its REST resources and its events are in [docs/SERVICES.md](../../docs/SERVICES.md). Contracts: `contracts/openapi/search/v1.yaml` and `contracts/proto/bibliotheca/search/v1/`.

## Run it

Copy `.env.example` to `.env` first.

- `make dev`, `make test`, `make lint` (rustfmt, clippy), `make build`, `make image`

## Layout

`src/main.rs` starts the HTTP server for probes; `src/lib.rs` holds the code under test.

## Before the first deploy

The checklist in [docs/SERVICES.md](../../docs/SERVICES.md#per-service-checklist): contracts, migrations, outbox and processed-events tables, probes and metrics, telemetry, Helm values, CI, dashboards and alerts, and a runbook in `docs/runbooks/`.
