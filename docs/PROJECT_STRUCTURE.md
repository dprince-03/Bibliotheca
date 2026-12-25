# Project structure

A written map of the monorepo. Top-level folders are decided; the client folders follow the 2026-12-14 decision (one app per platform); deeper layout is proposed. The owner scaffolds; this is the target.

```
bibliotheca/
├── README.md
├── CLAUDE.md
├── SECURITY.md
├── .claude/                     settings and skills for Claude
├── .github/
│   ├── workflows/               one workflow per service and client, path-filtered
│   ├── CODEOWNERS
│   └── pull_request_template.md
├── clients/
│   ├── marketing/               Next.js marketing website (JavaScript)
│   ├── web/                     Next.js Bibliotheca web app (JavaScript)
│   ├── desktop/                 Tauri 2 shell (Rust) bundling clients/web
│   ├── mobile/                  Compose Multiplatform (Kotlin): androidApp, iosApp, shared
│   ├── admin/                   Next.js staff admin (JavaScript)
│   └── shared/                  shared JavaScript packages: api client, i18n, design-system output
├── design/
│   └── tokens/                  design tokens exported from Figma (JSON)
├── services/
│   ├── platform/                shared Java library, not a service (ADR 0020)
│   ├── gateway/                 Envoy configuration
│   ├── auth/                    Java, Spring Boot
│   ├── users/
│   ├── library/
│   ├── membership/
│   ├── books/
│   ├── authors/
│   ├── borrow/
│   ├── files/                   Java API + workers/ (Rust)
│   ├── reading/
│   ├── notes/
│   ├── search/                  Rust (Tantivy)
│   ├── store/
│   ├── inventory/
│   ├── payments/
│   ├── invoice/
│   ├── ledger/
│   ├── notification/
│   ├── email/
│   ├── support/
│   ├── audit/
│   ├── classroom/
│   ├── analytics/
│   ├── chat/  room/  awards/  marketing/  integrations/
│   ├── media/                   audio/ and video/ (Java API, Rust workers)
│   ├── video/  voice/
│   ├── recommendations/         Python
│   └── translations/            Python
├── contracts/
│   ├── openapi/<service>/v1.yaml
│   ├── proto/bibliotheca/<service>/v1/*.proto
│   └── buf.yaml
├── deploy/                      Helm charts, values per environment, Argo CD apps
├── infra/                       OpenTofu or Terraform: clusters, networks, DNS, buckets
├── scripts/                     Go: dev tools, seed data, codegen helpers
└── docs/                        this documentation, plus CONTRIBUTING.md and CHANGELOG.md
```

## Inside a Java service (proposed)

```
services/borrow/
├── README.md                    what it owns, how to run, its events
├── PERSONAL_DATA.md             personal fields and how erasure works
├── Makefile                     dev, test, lint, build
├── Dockerfile
├── .env.example
├── compose.dev.yml              the service's own database and brokers for `make dev`
├── settings.gradle.kts
├── build.gradle.kts             Gradle, Kotlin DSL (decided 2026-12-24)
├── gradlew, gradle/wrapper/     the Gradle wrapper, committed
├── src/main/java/org/bibliotheca/borrow/
│   ├── api/                     REST controllers, request and response mapping
│   ├── domain/                  entities, rules, no framework code
│   ├── application/             use cases (lend, return, renew, grant access)
│   ├── infrastructure/          database, Kafka, RabbitMQ, HTTP clients
│   └── config/
├── src/main/resources/db/migration/   Flyway migrations
└── src/test/java/…              unit, integration (Testcontainers), contract tests
```

Rust engines live inside the service that owns them (`services/files/workers/`, `services/search/`) (proposed answer to the open question).

## Inside a client module

```
clients/web/src/features/library/
├── desk/                        screens, hooks, tests for lend and return
├── catalogue/
├── members/
├── money/
└── manage/
```

## Rules

- A service never imports another service's code. Shared code is only in generated contract clients.
- `clients/shared/` holds only code every JavaScript client needs; account-type code stays in its feature module.
- Generated code (API clients, Protobuf classes, tokens) goes in `generated/` folders and is never edited by hand.
