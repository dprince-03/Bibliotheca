# Systems: build or use

Which parts we build in-house and which proven open-source or third-party systems we use. Rule: build what makes Bibliotheca different (lending, licences, schools, the triangle); use proven systems for commodity infrastructure.

## Use (open source, self-hosted)

| Need | System | Status | Notes |
| --- | --- | --- | --- |
| API gateway | Envoy | P | Rust (Pingora) only if Envoy proves too slow |
| Event streaming | Apache Kafka (KRaft mode) | D | |
| Job queue | RabbitMQ | D | Custom workers consume |
| Relational database | PostgreSQL, PostGIS | D | |
| Document database | MongoDB | D | Only for the services listed in ARCHITECTURE.md |
| Cache | Redis (or Valkey) | D | |
| Search index | Tantivy (library) | P | Inside the Rust `search` service |
| Object storage | SeaweedFS or Ceph RGW | P | **Not MinIO:** its community edition stopped publishing binaries in October 2025 and entered maintenance mode in December 2025 |
| Copy protection | Readium LCP (license server is open source, BSD-3) | D | Production use needs an EDRLab certificate and a yearly fee; see below |
| E-book rendering | Readium toolkits (Kotlin, Swift, web) | P | Readium Kotlin and Swift toolkits on mobile; Readium web toolkit in the browser |
| Media conversion | ffmpeg, controlled by Rust | P | B5 |
| Calls and live events | LiveKit or mediasoup | P | B5; LiveKit preferred for built-in recording and SDKs |
| Authorisation server | Spring Authorization Server | P | Inside `auth`; OAuth 2.1 and OpenID Connect |
| Container platform | Kubernetes | D | |
| Telemetry | OpenTelemetry Collector, Grafana Tempo, Prometheus, Grafana | D | |
| Logs | Grafana Loki | P | Open question 21 |
| Errors | Sentry | D | Errors only, tagged with trace ID |
| Contract tooling | buf (Protobuf), an OpenAPI linter and diff tool | P | |
| Secrets | Kubernetes secrets sealed with SOPS or External Secrets | P | |
| GitOps delivery | Argo CD | P | |
| Infrastructure as code | OpenTofu or Terraform | P | |

## Use (third-party services)

| Need | Options | Status |
| --- | --- | --- |
| Email | Resend | D |
| Payments | Depends on the launch country (for example Paystack or Flutterwave in Nigeria; Stripe elsewhere) | Open |
| Identity checks for authors | A provider for ID and selfie checks in the launch country | Open |
| SMS | A provider with local delivery in the launch country | Open |
| Push notifications | Firebase Cloud Messaging, Apple Push Notification service | P |
| Maps and geocoding | OpenStreetMap tiles with a hosted tile provider, or a commercial maps API | Open |
| ISBN look-up | Open Library API first, then commercial sources if coverage is poor | P |

## Build (in-house)

| System | Why we build it |
| --- | --- |
| Lending, reservations, licences and queues (`borrow`) | The core of the product; no off-the-shelf system fits multi-tenant libraries plus schools plus authors |
| Schools (`classroom`) | The school model is ours: classes, assignments, soft and hard copies, graduation |
| Store, splits and service fees (`store`) | Our pricing model |
| Ledger | Small, critical and simple; double-entry rules are well known |
| Catalogue and approvals (`books`, `authors`) | Our rights, approvals and tenancy model |
| Notification routing | Our preferences, quiet hours and children's rules |
| Rust workers (search, files, import, similar-text) | Performance-critical; built on open libraries |

## Readium LCP: what it costs and needs

- The reference license server is open source, but production licences must be signed with a certificate from EDRLab, which certifies every server and reading app.
- EDRLab's pricing pages describe a yearly certification fee; one page also describes licence batches at a small per-transaction cost. Confirm current pricing with EDRLab before release 1.
- Organisations from countries on EDRLab's low-income list get a discount. Check whether the launch country qualifies.
- Production-grade client libraries are provided by EDRLab after signing their terms, not from the public repository.

If certification isn't ready for release 1, launch with copy protection off (authors are told) and turn it on later; the reading flow is designed for both.
