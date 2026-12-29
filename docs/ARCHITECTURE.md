# Architecture

Bibliotheca is a set of independent services, each owning its own data, behind one gateway, used by five client apps. This doc is the map; [SYSTEM_DESIGN.md](SYSTEM_DESIGN.md) walks through the main flows, and [SERVICES.md](SERVICES.md) describes each service.

## Principles (decided unless marked)

1. **Microservices, database per service.** No service reads another's database.
2. **Contracts first.** Every REST API, event and job is defined in `contracts/` and versioned.
3. **REST for questions that need an answer now; Kafka for facts that happened; RabbitMQ for one job done by one worker** (proposed).
4. **Tenants are organisations.** Author organisations, libraries and schools are tenants; readers are users who join them.
5. **Events carry IDs, not personal data**, so erasing an account doesn't mean rewriting event history (proposed).
6. **Deny by default.** Every service checks role and ownership itself.
7. **Observable from the first version**: OpenTelemetry traces, metrics and logs.
8. **Boring where possible.** Use proven open-source parts for gateways, search indexes, media servers and DRM instead of building them ([SYSTEMS.md](SYSTEMS.md)).

## System context

```mermaid
flowchart LR
  reader([Reader / parent / student])
  author([Author])
  librarian([Library staff])
  school([School admin / teacher])
  staff([Platform staff])
  visitor([Visitor])

  subgraph Bibliotheca
    mkt[Marketing website]
    app[Bibliotheca app\nweb · desktop · mobile]
    admin[Staff admin]
    backend[(Services)]
  end

  pay[Payment provider]
  idv[Identity check provider]
  mail[Email and SMS providers]
  push[Push services\nFCM · APNs]
  isbn[ISBN look-up sources]
  lcp[EDRLab LCP\ncertificates]

  visitor --> mkt
  reader & author & librarian & school --> app
  staff --> admin
  mkt & app & admin --> backend
  backend --> pay & idv & mail & push & isbn
  backend -.-> lcp
```

## Containers

```mermaid
flowchart TB
  subgraph clients [Clients]
    MKT[clients/marketing\nNext.js, server-rendered]
    WEB[clients/web\nNext.js]
    DESK[clients/desktop\nTauri wraps web]
    MOB[clients/mobile\nKotlin, Compose Multiplatform]
    ADM[clients/admin\nNext.js, internal]
  end

  GW[gateway\nEnvoy: routing, rate limits, JWT check, trace start]
  ADMGW[admin gateway\nseparate domain, IP allowlist]

  subgraph core [Core services]
    AUTH[auth] --- USERS[users]
    LIB[library] --- MEM[membership]
    BOOKS[books] --- AUTHORS[authors]
    BORROW[borrow] --- READING[reading] --- NOTES[notes]
    CLASS[classroom]
    SEARCH[search]
    FILES[files]
  end

  subgraph money [Money]
    STORE[store] --- INV[inventory]
    PAY[payments] --- LEDGER[ledger] --- INVOICE[invoice]
  end

  subgraph comms [Communication]
    NOTIF[notification] --- EMAIL[email]
    SUPPORT[support]
  end

  subgraph platform [Platform]
    AUDIT[audit]
    ANALYTICS[analytics]
  end

  KAFKA[(Kafka\nevents)]
  RMQ[(RabbitMQ\njobs)]
  OBJ[(Object storage\nS3-compatible)]
  OTEL[OpenTelemetry Collector]

  MKT & WEB & DESK & MOB --> GW
  ADM --> ADMGW
  GW & ADMGW --> AUTH & USERS & LIB & MEM & BOOKS & AUTHORS & BORROW & READING & NOTES & CLASS & SEARCH & FILES & STORE & PAY & NOTIF & SUPPORT
  core & money & comms --> KAFKA
  KAFKA --> ANALYTICS & AUDIT & SEARCH & NOTIF
  FILES & SEARCH & NOTIF --> RMQ
  FILES --> OBJ
```

Later batches add `chat`, `room`, `awards`, `marketing`, `integrations`, `media`, `video`, `voice`, `recommendations` and `translations` without changing this shape.

## Tenancy

| Concept          | Where it lives                                                                                           | Rule                                                                                                                      |
| ---------------- | -------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------- |
| Account (person) | `auth` (credentials), `users` (profile, family links)                                                | One per person, never tenant-owned                                                                                        |
| Tenant           | `library` owns tenants of type `library` and `school`; `authors` owns tenants of type `author` | Every tenant-owned row carries `tenant_id`                                                                              |
| Role in a tenant | `users` (staff and school roles), `membership` (readers), `classroom` (class roles)                | A person can hold roles in many tenants                                                                                   |
| Isolation        | PostgreSQL row-level security on `tenant_id`, set per request from the token                           | Staff tokens are scoped to one tenant at a time; reader tokens are not, so a reader sees their own records across tenants |

## Data stores

| Store                          | Used by                                                                 | Why                                                         |
| ------------------------------ | ----------------------------------------------------------------------- | ----------------------------------------------------------- |
| PostgreSQL                     | Most services (`library` with PostGIS for "near me")                  | Strict rules, transactions, row-level security              |
| MongoDB                        | `chat`, `notes`, `reading`, `notification`, `recommendations` | Flexible documents, high write volume                       |
| Redis                          | `gateway` rate limits, caches, desk sessions                          | Fast counters and short-lived data                          |
| Tantivy index                  | `search`                                                              | Full-text search, built by a Rust worker                    |
| Object storage (S3-compatible) | `files`, `media`                                                    | Books, covers, documents, audio, video                      |
| Kafka                          | Events between services                                                 | Durable facts many services listen to                       |
| RabbitMQ                       | Jobs                                                                    | One job for one worker, with retries and dead-letter queues |

## Communication rules

| Need                                          | Use                                                          | Example                                              |
| --------------------------------------------- | ------------------------------------------------------------ | ---------------------------------------------------- |
| Caller needs an answer now                    | REST over HTTP (JSON), via service-to-service authentication | `borrow` asks `membership` if a member is active |
| Something happened that others may care about | Kafka event, published through an outbox                     | `borrow.loan.started.v1`                           |
| A unit of work for one worker                 | RabbitMQ job                                                 | `files.scan.requested.v1`                          |

Timeouts default to 2 seconds; retries only on idempotent calls, with backoff and jitter; circuit breakers around every downstream call.

## Clients

One Bibliotheca app per platform shows the interface for the active account type. See [CLIENTS.md](CLIENTS.md).

| Client            | Talks to                                  | Notes                                                                |
| ----------------- | ----------------------------------------- | -------------------------------------------------------------------- |
| Marketing website | Public read-only APIs through the gateway | Server-rendered for search engines                                   |
| Web app           | Gateway                                   | Account types as feature modules                                     |
| Desktop app       | Gateway                                   | Tauri shell around the web app; scanner and offline helpers          |
| Mobile app        | Gateway                                   | Kotlin; offline database for downloads, notes and desk queue display |
| Staff admin       | Admin gateway                             | Separate domain, two-step sign-in, IP allowlist                      |

## Cross-cutting

- **Security:** [SECURITY_AND_PRIVACY.md](SECURITY_AND_PRIVACY.md)
- **Infrastructure:** [CLOUD_INFRASTRUCTURE.md](CLOUD_INFRASTRUCTURE.md)
- **Observability:** [OBSERVABILITY.md](OBSERVABILITY.md)
- **Decisions and reasons:** [adr/](adr/)
