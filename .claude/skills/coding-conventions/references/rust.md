# Rust (workers, search, desktop)

Source of truth: `docs/CODING_STANDARDS.md` (Rust), `docs/SERVICES.md` and `docs/CLIENTS.md` (desktop).

## Where Rust is used

| Where | What |
| --- | --- |
| `services/search/` | The search service, with a Tantivy index |
| `services/files/workers/` | Virus scan, type and size checks, EPUB and PDF inspection, LCP protection |
| `services/books/` import worker | CSV and MARC imports |
| `services/media/` workers (B5) | ffmpeg conversion |
| Similar-text check (B6) | Runs on book submission |
| `clients/desktop/` | Tauri 2 shell around the web app's static build |

Rust engines live inside the service that owns them (proposed).

## Style

- Latest stable edition. `rustfmt`; `clippy` with warnings as errors.
- Errors: `thiserror` in libraries, `anyhow` at binaries' edges.
- Async with Tokio.
- No `unsafe` without a comment and a reviewer from the owning team.
- Workers consume RabbitMQ jobs (`files.scan.requested.v1`) defined in Protobuf in `contracts/proto/`. They are idempotent: a repeat job does nothing new.
- Untrusted files (uploads) are parsed with size and time limits; never trust the file extension.
- OpenTelemetry SDK; continue the trace from the job's `traceparent`. No personal data in spans or logs.

## Desktop (Tauri 2)

- The shell adds only native extras: menus, signed auto-update, deep links, file access for imports and exports, offline storage, a scanner-ready indicator.
- Keep the Tauri capability list minimal; allow only the commands the web app needs.

## Tests

- Unit tests beside the code; integration tests in `tests/`.
