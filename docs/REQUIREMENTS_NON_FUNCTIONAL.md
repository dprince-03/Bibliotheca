# Non-functional requirements

How well the product must work. Every target here is **proposed** unless marked **decided**, and is checked by a test, a dashboard or an alert. Targets apply to production at release 1 scale (below).

## Release 1 scale assumptions (proposed)

| Measure | Target |
| --- | --- |
| Registered accounts | 500,000 |
| Daily active people | 50,000 |
| People reading at the same time, peak | 10,000 |
| Libraries and schools | 2,000 |
| Books in all catalogues | 5 million records |
| Desk transactions, peak | 50 per second across the platform |
| Checkouts, peak | 20 per second |

Design for 10 times these numbers without a redesign; scale out, not up.

## Performance

| Area | Target |
| --- | --- |
| API read requests (p95, server time) | under 300 ms |
| API write requests (p95) | under 800 ms |
| Desk scan to confirmation (p95, online) | under 1 second |
| Search results (p95) | under 500 ms |
| E-book opens, already downloaded | under 1 second |
| E-book opens, streamed, first page | under 3 seconds on a 3G-class connection |
| Mobile app cold start on a mid-range Android phone | under 3 seconds |
| Web pages: Core Web Vitals "good" thresholds (LCP 2.5 s, INP 200 ms, CLS 0.1) at the 75th percentile | met on public and reader pages |
| Low-data mode: home screen transfer | under 300 KB |
| Default timeout between services | 2 seconds (decided as proposal in plan) |

## Availability and recovery

| Area | Target |
| --- | --- |
| Reading, lending, sign-in, checkout | 99.9% a month (about 43 minutes of downtime) |
| Everything else | 99.5% a month |
| Recovery point objective (data that can be lost) | 15 minutes |
| Recovery time objective (time to restore service) | 4 hours |
| Backups | Continuous write-ahead log archive plus daily full backups, kept 35 days, restored and tested monthly |
| Degraded mode | If a non-core service fails, core journeys still work (for example, reading works if `recommendations` is down) |
| Offline | Downloaded books and notes work offline for 30 days; the desk shows a clear paused state |

## Scalability

- Every service is stateless behind the gateway and scales horizontally in Kubernetes.
- Bursty work (imports, media conversion, scans, emails) goes through RabbitMQ so bursts form a queue, not a spike.
- Databases: one per service; read replicas for read-heavy services (`books`, `search` source data, `reading`).
- Per-tenant fairness: rate limits per tenant and per user at the gateway, so one library's import can't slow others.

## Security (decided: details in [SECURITY_AND_PRIVACY.md](SECURITY_AND_PRIVACY.md))

- TLS 1.2+ everywhere, including between services.
- Data encrypted at rest: databases, object storage, backups.
- Passwords hashed with Argon2id. Access tokens 10 minutes; refresh tokens rotate on every use.
- Deny by default; every service checks role and ownership, never only the gateway.
- Dependencies scanned in CI; critical vulnerabilities fixed within 7 days.
- Audit log for every sensitive action, append-only.

## Privacy

- No personal data in logs, traces, metrics labels, events or error reports.
- Data minimisation: collect only what a feature needs.
- Account deletion: 30-day wait, then erasure of personal data; financial records kept as long as the law requires, without the profile (decided).
- Children's data: stricter defaults, parental consent, no marketing (see security doc).
- Data residency: decided with the launch country (open question).

## Accessibility (decided)

- WCAG 2.2 AA on every screen of every app.
- Touch targets at least 44 by 44 px on mobile.
- Works at 200% text size and at 320 px width.
- Automated accessibility checks in CI for web; manual screen-reader checks (VoiceOver, TalkBack, NVDA) before each release.

## Compatibility

| Platform | Supported |
| --- | --- |
| Web | Last two versions of Chrome, Edge, Firefox and Safari |
| Android | Android 8.0 and later; tested on low-memory devices (2 GB RAM) |
| iOS | Last two major versions |
| Desktop | Windows 10+, macOS 13+, Ubuntu 22.04+ |
| Barcode scanners | Any USB scanner that works as a keyboard |

## Internationalisation

- All text in translation files from day one; no text in images.
- Layouts allow text 40% longer than English.
- Money, dates and numbers formatted by locale; currency stored with every amount.
- Right-to-left layout ready, even if no right-to-left language launches first.

## Maintainability

- Each service builds, tests and deploys on its own.
- Contracts checked with `buf lint` and `buf breaking`, and OpenAPI diff, on every change.
- Test coverage: business logic at least 80% line coverage; every endpoint has a contract test.
- A new developer runs a service locally in under 30 minutes using `make dev`.

## Observability (decided: details in [OBSERVABILITY.md](OBSERVABILITY.md))

- Every service sends traces, metrics and logs through the OpenTelemetry Collector from its first version.
- Every log line carries the trace ID.
- Each service has dashboards and alerts on its service level objectives.

## Data retention (proposed)

| Data | Kept |
| --- | --- |
| Reading progress | While the account exists |
| Notes | While the account exists |
| Loans and reservations history | 2 years, then anonymised |
| Orders, payments, invoices, ledger | As tax law requires (commonly 6 to 7 years; set per country) |
| Audit log | 7 years |
| Application logs | 30 days |
| Traces | 7 days |
| Identity check results (not the ID itself) | While the author account exists, plus the legal minimum |
| School attendance records | While the school account exists |
