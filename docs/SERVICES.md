# Services

Every service in `services/`: what it owns, where its data lives, its language, and when it ships. Each service is a system on its own (decided): its own repo folder, database, Dockerfile, CI pipeline and deployment.

Labels: services and their purposes are decided unless marked **P** (proposed).

## Catalogue

| Service | Owns | Store | Language | Release |
| --- | --- | --- | --- | --- |
| `gateway` | Routing, rate limits, JWT check, CORS, trace start | Redis | Envoy (config) | R1 |
| `auth` | Credentials, sessions, tokens, two-step sign-in, pupil QR and picture-password sign-in | PostgreSQL | Java | R1 |
| `users` | People, profiles, preferences, family links, staff and school role grants, account deletion | PostgreSQL | Java | R1 |
| `library` | Tenants of type library and school, branches, verification, platform plans, active-member counts | PostgreSQL + PostGIS | Java | R1 |
| `membership` | Library membership plans, members, renewals, membership cards, sponsored groups (B3) | PostgreSQL | Java | R1 |
| `books` | Books, formats, contributors, rights, approvals, reviews and ratings | PostgreSQL | Java | R1 |
| `authors` | Author tenants, profiles, pen names, identity check results, claims | PostgreSQL | Java | R1 |
| `borrow` | Copies, reservations, loans, renewals, fines, digital access, licence seats and queues | PostgreSQL | Java | R1 |
| `files` | File records, uploads, checks, short-lived links, LCP licences | PostgreSQL + object storage | Java API, Rust workers | R1 |
| `reading` | Reading progress, sync, daily summaries | MongoDB | Java | R1 |
| `notes` | Highlights, notes, bookmarks, exports | MongoDB | Java | R1 |
| `search` | Public index of every catalogue | Tantivy | Rust | R1 |
| `store` | Baskets, checkout saga, orders per seller, licence sales, splits, discounts (B3) | PostgreSQL | Java | R1 |
| `inventory` | Print stock for sale per branch, holds | PostgreSQL | Java | R1 |
| `payments` | Charges, subscriptions, refunds, payouts, provider webhooks | PostgreSQL | Java | R1 |
| `invoice` | Numbered invoices and receipts | PostgreSQL | Java | R1 |
| `ledger` | Double-entry, append-only money records | PostgreSQL | Java | R1 |
| `notification` | Who, which channel, when; preferences, quiet hours, in-app inbox, push | MongoDB | Java | R1 |
| `email` | Sending email and delivery history | PostgreSQL | Java | R1 |
| `support` | Tickets, abuse reports, moderation actions, appeals, takedowns | PostgreSQL | Java | R1 |
| `audit` | Append-only record of sensitive actions | PostgreSQL | Java | R1 |
| `classroom` **P** | Levels, classes, enrolments, assignments, materials, school rules, transfers, graduation, school reports | PostgreSQL | Java | R1 |
| `analytics` | Dashboards built from events | PostgreSQL (columnar extension or ClickHouse later) | Java | R1 basic |
| `chat` | Conversations, messages, shared inboxes, message requests | MongoDB | Java (virtual threads) | B2 |
| `room` | Book clubs, schedules, chapter discussions, spoiler hiding | PostgreSQL | Java | B2 |
| `awards` | Goals, streaks, badges, challenges | PostgreSQL | Java | B3 |
| `marketing` | Campaigns, promotions, paid placements | PostgreSQL | Java | B3 |
| `integrations` **P** | API keys, webhook subscriptions, signed deliveries, delivery log | PostgreSQL | Java | B4 |
| `media` | Audio (`media/audio`) and video (`media/video`) conversion and streaming | PostgreSQL + object storage | Java API, Rust workers (ffmpeg) | B5 |
| `video` | Video calls and live events (through a media server) | PostgreSQL | Java | B5 |
| `voice` | Voice calls (separate from `video` so one failing doesn't stop the other) | PostgreSQL | Java | B5 |
| `recommendations` | Suggestions with reasons | MongoDB | Python | B6 |
| `translations` | Machine translation with permission | PostgreSQL + object storage | Python | B6 |

## Release 1 service details

For each service: main REST resources (all under `/v1`), events it publishes, and events it listens to. Event names below drop the `.v1` suffix for space; the full list with versions is in [EVENTS_AND_JOBS.md](EVENTS_AND_JOBS.md).

| Service | Main resources | Publishes | Listens to |
| --- | --- | --- | --- |
| `auth` | `accounts`, `email-verifications`, `email-verification-links`, `password-reset-links`, `password-resets`, `jwks`, `sessions`, `tokens`, `mfa`, `me/roles`, `pupil-sessions` | `auth.account.registered`, `auth.session.started` | `users.account.deleted`, `users.account.suspended`, `users.role.granted`, `users.role.revoked` |
| `users` | `me`, `people`, `families`, `children`, `consents`, `role-grants`, `deletions`, `exports` | `users.account.suspended`, `users.account.deleted`, `users.family.changed`, `users.role.granted` | `auth.account.registered`, `library.application.decided`, `library.staff-invitation.accepted` |
| `library` | `tenants`, `applications`, `branches`, `plans`, `loan-rules`, `staff-invitations` | `library.application.decided`, `library.tenant.changed`, `library.staff-invitation.accepted`, `library.plan.lapsed`, `library.plan.changed` | `users.account.deleted`, `payments.subscription.*`, `membership.active-count.changed` |
| `membership` | `membership-plans`, `memberships`, `cards` | `membership.started`, `membership.ended`, `membership.active-count.changed` | `payments.payment.succeeded`, `library.plan.lapsed` |
| `books` | `books`, `formats`, `contributors`, `rights`, `submissions`, `reviews`, `imports` | `books.book.published`, `books.book.withdrawn`, `books.book.hidden` | `support.content.actioned` |
| `authors` | `authors`, `identity-checks`, `claims`, `pen-names` | `authors.identity.verified`, `authors.identity.failed` | `users.account.deleted` |
| `borrow` | `copies`, `reservations`, `loans`, `renewals`, `fines`, `access`, `licences`, `queues` | `borrow.loan.started`, `borrow.book.returned`, `borrow.hold.ready`, `borrow.queue.turn`, `borrow.copy.availability-changed` | `store.order.completed`, `classroom.enrolment.*`, `membership.*`, `books.book.withdrawn` |
| `files` | `uploads`, `files`, `links`, `lcp-licences` | `files.file.ready`, `files.file.blocked` | `users.account.deleted` |
| `reading` | `progress`, `sessions` | `reading.daily.completed`, `reading.book.finished` | – |
| `notes` | `notes`, `highlights`, `bookmarks`, `exports` | – | `users.account.deleted` |
| `search` | `search`, `suggest` | – | `books.*`, `borrow.copy.availability-changed`, `library.*` |
| `store` | `baskets`, `checkouts`, `orders`, `refunds`, `splits` | `store.order.completed`, `store.order.refunded` | `payments.payment.*`, `inventory.hold.expired` |
| `inventory` | `stock`, `holds` | `inventory.hold.expired` | `store.order.completed` |
| `payments` | `charges`, `subscriptions`, `payouts`, `webhooks` | `payments.payment.succeeded`, `payments.payment.failed`, `payments.payment.refunded`, `payments.subscription.*`, `payments.payout.*` | `store.*` |
| `invoice` | `invoices` | `invoice.issued` | `payments.payment.succeeded`, `payments.payment.refunded` |
| `ledger` | `entries`, `balances` (internal) | – | `payments.*`, `store.*` |
| `notification` | `inbox`, `preferences`, `devices` | – | most domain events |
| `email` | internal only | `email.delivery.failed` | job `email.send` |
| `support` | `tickets`, `reports`, `actions`, `appeals` | `support.content.actioned`, `support.report.created` | – |
| `audit` | `audit-events` (read only, `audit.read` role) | – | `audit.action.recorded.v1` |
| `classroom` | `levels`, `classes`, `enrolments`, `imports`, `assignments`, `materials`, `rules`, `transfers`, `reports`, `me/school` | `classroom.enrolment.activated`, `classroom.assignment.created`, `classroom.student.graduated`, `classroom.student.transferred` | `users.account.deleted`, `store.order.completed` (class licences) |
| `analytics` | `dashboards/*` (read only) | – | all domain events |

## Ownership boundaries that are easy to get wrong

- **`auth` vs `users`:** `auth` owns *how you prove who you are*; `users` owns *who you are* and which roles you hold (proposed, matches Group A proposals).
- **`notification` vs `email`:** `notification` decides; `email` only sends.
- **`library` vs `classroom`:** a school is a tenant in `library`; everything about classes and teaching is in `classroom`.
- **`borrow` vs `store`:** `store` sells licences; `borrow` enforces who can open what, right now.
- **`files` vs `books`:** `books` keeps the file ID; `files` keeps the file and decides who may download it, after asking the owning service.

## Per-service checklist

Every service has, before its first deploy:

- [ ] OpenAPI spec and Protobuf messages in `contracts/`
- [ ] Its own database and migrations
- [ ] Outbox table (if it publishes) and processed-events table (if it consumes)
- [ ] Health (`/healthz`), readiness (`/readyz`) and metrics endpoints
- [ ] OpenTelemetry agent or SDK configured
- [ ] Dockerfile, Helm chart values, CI pipeline filtered to its folder
- [ ] Dashboards and alerts for its service level objectives
- [ ] A runbook in `docs/runbooks/`
