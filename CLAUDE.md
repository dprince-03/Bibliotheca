# CLAUDE.md

Instructions for Claude and other AI coding agents working in this repository. Keep this file short; details live in `docs/`.

## The project

Bibliotheca connects readers, authors, libraries and schools. It is a microservice platform with one web app, one desktop app, one mobile app, a separate marketing website and a separate internal staff admin. Read `docs/README.md` first.

## Current phase

**Scaffolded (2026-12-24).** Every service and client is a runnable shell: it builds, answers its health checks and has one passing test. There is no business logic yet. The owner lifted the planning block on `services/`, `clients/`, `contracts/`, `deploy/`, `infra/` and `scripts/`.

- Build features only when the owner asks, in the order in `docs/ROADMAP.md`.
- Claude may commit, push, publish branches, open pull requests and merge them (decided 2026-12-28). Merge each pull request before starting the next branch. Never add Claude as a co-author or contributor: no `Co-Authored-By` trailer and no attribution line in pull requests. No force-push or other destructive Git commands.
- Record every decision in `docs/` and add a line to `docs/CHANGELOG.md`.

## Non-negotiable rules

1. **No TypeScript anywhere.** Next.js apps use JavaScript. Use JSDoc comments for types where they help.
2. **Each service owns its database.** Never read or write another service's database. Talk through `contracts/` only.
3. **Every API is versioned**: REST paths (`/v1/...`), Kafka events (`service.thing.happened.v1`), RabbitMQ jobs.
4. **Tenants are organisations only** (authors, libraries, schools). Readers are users. Every tenant-owned row carries `tenant_id` and is protected by PostgreSQL row-level security.
5. **Money** is stored as whole numbers in the currency's smallest unit, with a currency code. Never floating point.
6. **IDs** are UUIDv7. Timestamps are UTC.
7. **No personal data** in logs, traces, span attributes, baggage, Kafka events or error reports. Events carry IDs.
8. **Secrets never go in Git.** Use `.env.example` with dummy values.
9. **Children's data** follows the rules in `docs/SECURITY_AND_PRIVACY.md`. When unsure, ask.
10. **Accessibility** is required: WCAG 2.2 AA on every screen.

## Languages

| Where | Language |
| --- | --- |
| Services (default) | Java 21+, Spring Boot |
| Heavy workers (media, search, files, import, similar-text) | Rust |
| Recommendations, translations, server read-aloud | Python |
| Web, marketing, admin | JavaScript, Next.js |
| Mobile | Kotlin, Compose Multiplatform |
| Desktop | Rust, Tauri |
| `scripts/` | Go |

## Where things are

| Need | Look in |
| --- | --- |
| What to build | `docs/REQUIREMENTS_FUNCTIONAL.md`, `docs/ROADMAP.md` |
| Quality targets | `docs/REQUIREMENTS_NON_FUNCTIONAL.md` |
| Which service owns what | `docs/SERVICES.md` |
| Tables and conventions | `docs/DATA_MODEL.md` |
| REST rules | `docs/API.md` |
| Events and jobs | `docs/EVENTS_AND_JOBS.md` |
| Security and privacy | `docs/SECURITY_AND_PRIVACY.md` |
| Code style | `docs/CODING_STANDARDS.md` |
| Tests | `docs/TESTING.md` |
| Why a decision was made | `docs/adr/` |
| Words and their meaning | `docs/GLOSSARY.md` |
| Design for the designer | the shared design doc linked in `docs/README.md` |

## Commands

Every service, worker, client and top-level folder has a `Makefile` with the same targets. Run them from that folder.

| Target | Does |
| --- | --- |
| `make dev` | Starts local dependencies (`compose.dev.yml`) and runs it |
| `make test` | Tests. Java tests use Testcontainers, so Docker must be running |
| `make lint` | Formatting and lint (Spotless, ESLint and Prettier, rustfmt and clippy, Ruff and mypy, gofmt and go vet, buf, helm lint, `tofu validate`) |
| `make build` | Builds it |

Extras: `make image` in services; `make breaking` in `contracts/`; `make local` in `infra/` (kind cluster) and `deploy/` (`SERVICE=<name>`).

Tools: JDK 21+, Docker, Node 24+, uv, Rust, Go 1.26+, buf, Helm, OpenTofu. Mobile also needs the Android SDK; iOS needs a Mac.

## Working style

- Plain, short sentences in docs. Sentence case headings.
- Mark every rule as **decided**, **proposed** or **not decided**.
- Ask before guessing. If a doc and the owner disagree, the owner wins; update the doc.
- Challenge weak decisions with reasons, as a senior engineer would.
