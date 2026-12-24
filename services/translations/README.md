# translations

A runnable shell: it starts, answers `/healthz` and `/readyz`, and has one passing test. No business logic yet. This service ships in batch 6 (intelligence); build it then, not before.

| | |
| --- | --- |
| Owns | Machine translation with permission |
| Store | PostgreSQL + object storage |
| Language | Python |
| Ships in | batch 6 (intelligence) |

The full description, its REST resources and its events are in [docs/SERVICES.md](../../docs/SERVICES.md). Contracts: `contracts/openapi/translations/v1.yaml` and `contracts/proto/bibliotheca/translations/v1/`.

## Run it

Copy `.env.example` to `.env` first.

- `make dev`, `make test`, `make lint` (Ruff, mypy), `make build`, `make image`. Uses [uv](https://docs.astral.sh/uv/).

## Layout

`app/` holds the service; `tests/` its tests.

## Before the first deploy

The checklist in [docs/SERVICES.md](../../docs/SERVICES.md#per-service-checklist): contracts, migrations, outbox and processed-events tables, probes and metrics, telemetry, Helm values, CI, dashboards and alerts, and a runbook in `docs/runbooks/`.
