# Architecture decision records

One file per significant decision: the context, the choice, its consequences and the options rejected. A record is never edited after it is accepted; a new record supersedes it.

| # | Decision | Status |
| --- | --- | --- |
| [0001](0001-record-architecture-decisions.md) | Record architecture decisions | Accepted |
| [0002](0002-microservices-database-per-service.md) | Microservices with a database per service | Accepted |
| [0003](0003-java-spring-boot-services.md) | Java and Spring Boot as the default for services | Accepted |
| [0004](0004-javascript-no-typescript.md) | JavaScript, not TypeScript, in web clients | Accepted |
| [0005](0005-kafka-events-rabbitmq-jobs.md) | Kafka for events, RabbitMQ for jobs | Accepted |
| [0006](0006-postgresql-default-mongodb-limited.md) | PostgreSQL by default, MongoDB for a few services | Accepted |
| [0007](0007-tenants-are-organisations.md) | Tenants are organisations, with row-level security | Accepted (RLS proposed) |
| [0008](0008-one-app-per-platform.md) | One app per platform, with four account types | Accepted |
| [0009](0009-schools-on-library-tenancy.md) | Schools built on library tenancy plus a `classroom` service | Proposed |
| [0010](0010-versioned-contracts.md) | Versioned contracts: OpenAPI and Protobuf | Accepted (Protobuf proposed) |
| [0011](0011-opentelemetry-from-day-one.md) | OpenTelemetry from the first version | Accepted |
| [0012](0012-readium-lcp-copy-protection.md) | Readium LCP for copy protection | Accepted |
| [0013](0013-tauri-desktop-reuses-web.md) | Tauri desktop app reusing the web app | Accepted |
| [0014](0014-compose-multiplatform-mobile.md) | Compose Multiplatform for Android and iOS | Proposed |
| [0015](0015-object-storage-not-minio.md) | Object storage without MinIO | Proposed |
| [0016](0016-envoy-gateway.md) | Envoy as the gateway | Proposed |
| [0017](0017-separate-staff-admin.md) | A separate internal staff admin app | Accepted |
| [0018](0018-release-in-batches.md) | Ship in batches, release 1 first | Accepted |
| [0019](0019-pricing-model.md) | Pricing: fee by plan, no fee on donations, licence types | Accepted |
| [0020](0020-shared-java-platform-library.md) | A shared Java platform library | Accepted (publishing proposed) |
| [0021](0021-auth-secrets-encrypted-in-its-database.md) | auth keeps its keys and secrets encrypted in its own database | Accepted |
| [0022](0022-secret-links-by-direct-call.md) | Secret links reach notification by a direct call, not an event | Accepted |
| [0023](0023-email-address-only-in-auth.md) | A person's email address is kept only in auth | Accepted |
| [0024](0024-service-tokens-from-auth.md) | Services get tokens from auth with their own secret | Accepted |
| [0025](0025-web-tokens-stay-on-the-server.md) | The web app keeps sign-in tokens on its server | Accepted |
| [0026](0026-platform-staff-through-the-admin-gateway-only.md) | Platform staff work through the admin gateway only | Proposed |

## Template

```markdown
# NNNN. Title

- Status: Proposed | Accepted | Superseded by NNNN
- Date: YYYY-MM-DD

## Context
## Decision
## Consequences
## Alternatives considered
```
