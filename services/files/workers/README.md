# files-worker

Virus scan, type and size checks, EPUB and PDF inspection, LCP protection. A Rust worker owned by the `files` service; it consumes RabbitMQ jobs defined in `contracts/proto/bibliotheca/files/v1/` (docs/EVENTS_AND_JOBS.md) and must be idempotent.

A runnable shell for now: it serves `/healthz` and `/readyz` and has one passing test.

- `make test`, `make lint` (rustfmt, clippy), `make build`, `make image`
