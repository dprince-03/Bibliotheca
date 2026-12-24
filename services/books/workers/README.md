# books-import-worker

CSV and MARC catalogue imports with a row report. A Rust worker owned by the `books` service; it consumes RabbitMQ jobs defined in `contracts/proto/bibliotheca/books/v1/` (docs/EVENTS_AND_JOBS.md) and must be idempotent.

A runnable shell for now: it serves `/healthz` and `/readyz` and has one passing test.

- `make test`, `make lint` (rustfmt, clippy), `make build`, `make image`
