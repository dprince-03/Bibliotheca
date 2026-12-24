---
name: coding-conventions
description: Bibliotheca coding standards for Java and Spring Boot services, JavaScript Next.js clients (no TypeScript), Kotlin Compose Multiplatform mobile, Rust workers and the Tauri desktop shell, Python ML services and Go scripts — layout, naming, errors, logging, config, tenancy, money and style. Use this skill whenever writing, editing, refactoring or reviewing code in this repository, even for small changes, and when the user asks "how should I structure this", "clean this up" or "make this consistent".
---

# Coding conventions

## Authority

The project docs win over this skill. Read them first:

- `docs/CODING_STANDARDS.md`: the rules per language
- `docs/PROJECT_STRUCTURE.md`: folder layout of services and clients
- `docs/DATA_MODEL.md`, `docs/API.md`, `docs/EVENTS_AND_JOBS.md`: data, REST and messaging rules
- `CLAUDE.md` (repo root): the non-negotiable rules

Once code exists, the existing code in the same service or client wins over the defaults here. If code conflicts with a security or privacy rule, follow the rule and say so.

## Workflow

1. Find where the change lives: a service in `services/<name>/` or a client in `clients/<app>/`.
2. Read the matching reference:

| Where | Language | Reference |
| --- | --- | --- |
| Most services | Java, Spring Boot | `references/java-spring.md` |
| `clients/web`, `clients/marketing`, `clients/admin` | JavaScript, Next.js | `references/react-nextjs.md` |
| `clients/mobile` | Kotlin, Compose Multiplatform | `references/kotlin-compose.md` |
| `search`, workers in `files`, `books`, `media`; `clients/desktop` | Rust (Tauri for desktop) | `references/rust.md` |
| `recommendations`, `translations` | Python | `references/python.md` |
| `scripts/` | Go | `references/go-scripts.md` |

3. Read two or three neighbouring files and match them.
4. Write the code, then check it against the rules below.

## Rules for every language

**Hard rules (decided)**

- No TypeScript files anywhere. JavaScript with JSDoc where types help.
- A service never reads another service's database or imports another service's code. It talks through `contracts/` only: REST, Kafka events, RabbitMQ jobs.
- Every API, event and job is versioned (`/v1/...`, `service.thing.happened.v1`).
- Money is an integer in the currency's smallest unit (`amount_minor`) plus an ISO 4217 code. Never floats, never decimals in JSON.
- IDs are UUIDv7. Times are UTC (`timestamptz`, RFC 3339 with `Z`).
- No personal data in logs, traces, span attributes, baggage, metric labels, events or error reports. Log IDs.
- No secrets in Git. Each service has a `.env.example` with dummy values.

**Tenancy**

- Tenants are organisations (author organisations, libraries, schools). Readers are not tenants.
- The tenant comes from the verified token, never from the request body or URL alone.
- Every tenant-owned row has `tenant_id`; PostgreSQL row-level security is the second line of defence, never the only one.
- Not yours, or not in your tenant: return 404.

**Structure**

- Layers: `api` (transport) → `application` (use cases) → `domain` (rules, no framework code) → `infrastructure` (database, Kafka, RabbitMQ, HTTP clients).
- Group by feature inside a layer when it grows. No `utils`, `helpers` or `common` dumping grounds.

**Naming**

- Names say what things are: `activeLoanCount`, not `cnt`. Booleans read as questions: `isOverdue`, `hasSeat`.
- Use the words in `docs/GLOSSARY.md` (`loan`, `reservation`, `copy`, `licence`, `enrolment`). British spelling in names and text (`licence`, `catalogue`).

**Errors**

- Domain errors map to RFC 9457 problem details in one place per service, with a stable `code` (see `docs/API.md`).
- Never leak stack traces, SQL or internal names to callers.

**Messaging**

- Publish events through the transactional outbox, in the same transaction as the change.
- Consumers record `event_id` in `processed_events` and skip repeats.
- Events carry IDs and minimal facts; listeners fetch details by API.

**Comments**

- Explain why, not what. No commented-out code. Every public function, endpoint and event is documented.

## Self-check before finishing

- [ ] Matches the docs and the neighbouring files
- [ ] No TypeScript, no cross-service database access or code imports
- [ ] Tenant from the token; ownership checked; 404 for not-yours
- [ ] Money as integer minor units plus currency; times in UTC
- [ ] No personal data in logs, traces or events
- [ ] Outbox for published events; idempotent consumers
- [ ] Contract in `contracts/` updated first if an API, event or job changed
- [ ] Tests added (see `testing-standards`)
