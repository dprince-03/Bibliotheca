# Plan

## Technology stack (2026-12-10)

### Context

The project restarted from a clean slate on 2026-12-10. Purpose, product
scope and first version are not agreed yet; the stack was chosen first.

### Decisions (chosen by the project owner)

| Area | Choice |
|---|---|
| Backend | Java, Spring Boot |
| Frontend and web app | Next.js, in JavaScript. No TypeScript anywhere in the project |
| Mobile (Android and iOS) | Kotlin |
| Desktop | Rust |
| Core engines, not yet defined | Rust |
| Recommendation system | Python |
| Translations | Python, with machine learning |
| Databases | PostgreSQL, MongoDB |
| Cache | Redis |
| Event streaming | Kafka |
| Job queue and broker | RabbitMQ, run by custom workers |
| File storage | S3-compatible bucket, self-hosted locally |
| Email | Resend |
| Containers | Kubernetes |
| Monitoring and DevOps | Prometheus, Grafana, Sentry, others to be chosen |
| Discoverability | SEO, AEO |
| API documentation | OpenAPI |
| Tracing and telemetry | OpenTelemetry, OpenTelemetry Collector, Grafana Tempo |

### Explicitly open questions

- What the project is for, and which goal wins in a conflict
- Which product comes first, and what its first version includes
- What the Rust core engines do
- Which data goes in MongoDB rather than PostgreSQL
- Mobile and desktop frameworks
- Service boundaries (proposal below, not agreed)
- Which S3-compatible server to use
- The remaining monitoring and DevOps tools

## Architecture (2026-12-10)

### Decisions (chosen by the project owner)

- Microservices.
- Each service has its own database. No service reads another's database.
- A job queue and broker is part of the system.
- Files live in an S3-compatible bucket, hosted locally.

### Proposed service map (not agreed)

Superseded in part by the project structure below.

| Service | Owns | Storage |
|---|---|---|
| Gateway | Routing, rate limits | Redis |
| Identity | Users, roles, login | PostgreSQL |
| Catalogue | Books, authors, editions | MongoDB |
| Lending | Copies, loans, holds, fines | PostgreSQL |
| Media | File records, access rights | PostgreSQL, S3 bucket |
| Store | Stock for sale, orders, payments | PostgreSQL |
| Notification | Email delivery history | PostgreSQL |
| Recommendation | Activity, suggestions | MongoDB |

### Proposed messaging rule (not agreed)

- Kafka: facts several services may care about ("book returned").
- RabbitMQ: one job for one worker ("send this email").

## Observability (2026-12-10)

### Decisions

- Every service sends telemetry to an OpenTelemetry Collector from its first
  version. Traces go to Grafana Tempo, metrics to Prometheus.
- Java services start with the OpenTelemetry Java agent. Python and Rust use
  the OpenTelemetry SDKs.
- Trace context uses the W3C `traceparent` header across HTTP, Kafka and the
  job queue.
- Each outbox row stores `traceparent`, and the publisher restores it.
  Otherwise the published message starts an unrelated trace.
- Traces start at the Gateway, which ignores `traceparent` from public clients.
- Every log line carries the trace ID.
- No personal data in spans or baggage.
- Sentry handles errors only, tagged with the trace ID.
- Local environments sample every trace; production samples fewer.

### Explicitly open questions

- The production sampling rate
- Where logs are stored

## Project structure (2026-12-10)

### Decisions (chosen by the project owner)

- Top level: `clients/`, `contracts/`, `deploy/`, `infra/`, `services/`.
- Clients: `admin`, `desktop`, `mobile`, `web`, divided by audience as listed
  under Clients and design.
- Services: `analytics`, `audit`, `auth`, `authors`, `awards`, `books`,
  `borrow`, `chat`, `email`, `files`, `gateway`, `inventory`, `invoice`,
  `ledger`, `library`, `marketing`, `media`, `membership`, `notes`,
  `notification`, `payments`, `reading`, `recommendations`, `room`, `search`,
  `store`, `support`, `translations`, `users`, `video`, `voice`.
- `media` is one service with two parts, `media/audio` and `media/video`.
- `borrow` covers all lending. There is no separate lending service.
- Folder names are lowercase.
- Each folder under `services/` is a system on its own.

### Explicitly open questions

- How responsibilities divide between `auth` and `users`
- How `Email` differs from `Notification`
- Who uses `Chat`, and for what
- What `library` does
- Which services are built first
- How `deploy/` differs from `infra/`
- Where the Rust engines live

## Tenancy and authors (2026-12-10)

### Decisions (chosen by the project owner)

- The system serves many separate libraries (multi-tenant).
- Authors have their own accounts, so `authors` stays separate from `books`.
- Libraries do not share a book catalogue; each library has its own.
- Libraries and authors both sell in the store.

### Proposed (not agreed)

- One login per person, with memberships and roles per library.
- Shared tables with a tenant ID, enforced by PostgreSQL row-level security.
- An author account is a tenant too, so a book belongs to one library or one
  author.
- An author profile can exist without an account and be claimed later.

### Explicitly open questions

- Which country the platform launches in (decides the payment provider)
- Whether the platform takes a commission on sales

## Service purposes (2026-12-10)

### Decisions (chosen by the project owner)

| Service | Purpose |
|---|---|
| `files` | Records the location of every document and retrieves them for the admin dashboard |
| `media` | Stores and processes audiobooks (`audio/`) and video books (`video/`) |
| `room` | Virtual book clubs for authors and fans |
| `video` | Video calls, for libraries and authors |
| `voice` | Audio calls, for libraries and authors |
| `notes` | Note taking |
| `reading` | Reading progress, which `awards` depends on |
| `awards` | Rewards regular users for daily progress |
| `translations` | Translates documents into other languages with machine learning, written in Python |

`video` and `voice` stay separate, so one failing does not take down the other.

## Planning agenda (2026-12-10)

### Decisions (chosen by the project owner)

- No coding yet. Every area is planned in depth first.

### Proposed order (not agreed)

1. Purpose, users and revenue
2. Features and rules of each service
3. Data owned by each service
4. APIs, events and jobs
5. Security, privacy and moderation
6. Clients and design
7. Rust engines and recommendations
8. Failure handling and testing
9. Infrastructure, delivery and monitoring
10. SEO and AEO
11. Build order

## Purpose, users and revenue (2026-12-10)

### Decisions (chosen by the project owner)

- Users include internal office staff, besides readers, authors, librarians,
  library owners, platform admins and support staff.
- Main goal: bring the library closer to people by connecting readers,
  libraries and authors in a triangle, each with the other two, and opening
  up resources that people cannot easily reach.
- Access barriers that matter most: distance, rarity, cost, disability.
- Language is handled by machine learning; poor internet by offline access.
- Readers can search across all libraries.
- Delivering physical books is left for later.
- The platform takes a share of reader memberships.
- Both the platform and each library have internal offices.
- Subscriptions are paid both by readers to libraries and by libraries to the
  platform.
- Revenue: commission on sales, and library membership subscriptions.
- The launch country is not decided.

### Proposed (not agreed)

- Until a country is chosen: store a currency with every amount, hide the
  payment provider behind one interface, and make tax rules configurable.
- Chat gives each library one shared inbox; `support` handles problems with
  the platform.
- Staff get access by department, and sensitive actions are logged.
- A `search` service indexes every library's public listings.
- Libraries can buy lending licences for authors' books.
- Translating a book needs the rights holder's permission, unless it is
  public domain or openly licensed.

### Explicitly open questions

## Group A: gateway, auth, users, library (2026-12-10)

### Decisions (chosen by the project owner)

- A library registers itself with a form: number of branches, location, and
  copies of its government registration documents as proof that it exists.
- A library holds a platform licence, monthly or yearly by subscription.
- A library's subscription price depends on its number of memberships, not
  its branches.
- One membership covers all of that library's branches.
- Free and sponsored members do not count towards a library's price.
- Each library chooses whether a family shares one membership.
- The age at which a child's account becomes their own follows the law of
  their country.
- Children can have accounts, linked to a family account. Parents can see
  what their children read.
- A reader searches from their dashboard, sees libraries nearby, and chooses
  which to join. A reader can hold memberships with several libraries.

### Proposed (not agreed)

- Users owns the person. Library owns the organisation, its branches and its
  staff. Membership owns plans, members and renewals.
- Verification (documents) and licence (subscription) are separate statuses.
- A library pays after approval, not before.
- A lapsed licence gets a 14-day grace period, then blocks new loans, sales
  and members. Existing loans and purchases are unaffected.
- Documents are private, encrypted, malware-scanned, and visible only to the
  verification office.
- Member prices come in bands, counting active members only.
- Users owns family links. A child can see that a parent can see their
  reading; private notes stay private.
- Children cannot message or call adults outside the family by default, and
  purchases need a parent's approval.
- Staff tokens are tied to one library. Reader tokens are not, so a reader
  sees their own records across every library.

## Group B: books, authors, files, media, search (2026-12-10)

### Decisions (chosen by the project owner, 2026-12-11)

- An author's book needs platform approval before publication.
- Anyone can join as an author, after an identity check.
- Visitors without an account can see book, author and library pages, and can
  search.
- A free account gets three free reads within one 21-day period. Only books
  whose author or library opts in are included.

### Proposed (not agreed)

- A book has one or more formats (print, e-book, audiobook, video book).
  Borrow owns the loanable copies.
- Every book carries a rights record, age rating and accessibility details.
- Librarians add books by ISBN lookup, bulk import (CSV, MARC) or by hand.
- Withdrawing a book stops new loans and sales; existing ones are unaffected.
- A copyright complaint can hide a book while moderation reviews it.
- Authors can publish under a pen name; only verification sees the legal name.
- Files asks the owning service before issuing a short-lived link.
- Author checks come in stages: email, phone and MFA to join; ID and selfie
  before the first book; bank and tax details before the first payout.
- An outside provider runs the ID check. We store the result, not the ID.
- Each book also gets an authorship check: a signed declaration and a
  plagiarism scan, since an ID does not prove who wrote a book.
- Search groups results by ISBN and shows which libraries have the book.

## Group C: borrow, reading, notes, awards (2026-12-11)

### Decisions (chosen by the project owner)

- Libraries can charge late fines.
- Awards are badges only.
- Librarians can see their members' reading progress.
- Digital books are unlimited by default: members open them with no loan.
  Loans exist only where the author or rights holder sets a limit.

### Proposed (not agreed)

- Each library sets its own loan rules; the platform supplies defaults:
  14-day print loans, 5 books at once, 2 renewals, 3 days to collect a hold.
- Holds are first come, first served. A book with a hold cannot be renewed.
- A digital loan ends automatically.
- Offline reading works with or without a loan.
- Fines are capped at the book's price, never charged to children, and the
  platform takes no share.
- Librarians see progress only for their own library's books, never notes,
  and readers are told.
- Borrow's database guarantees a copy has only one active loan.
- Reading syncs progress across devices and publishes a daily summary.
- Notes are private by default and kept after a loan ends.
- A daily goal earns awards. Children are left out of public rankings.

## Group D: chat, room, video, voice, notification, email, support (2026-12-11)

### Decisions (chosen by the project owner)

- Readers can message each other privately.
- Readers, libraries and authors can all create rooms, including private
  rooms such as student groups.
- Libraries and authors start calls; readers request one.

### Proposed (not agreed)

- Chat carries reader-library, reader-author and library-author
  conversations, and the messages inside rooms.
- Authors choose who can message them.
- A first message from a stranger arrives as a request. Adults cannot message
  children outside their family.
- A child needs a parent's approval to create or join a room.
- Moderators read private messages only when someone reports them.
- Rooms have a current book, a schedule, moderators, and discussion by
  chapter that hides spoilers.
- Video and voice cover private calls, room sessions and live events.
  Recording needs everyone's consent.
- Notification picks the channel (in-app, push, email) and respects
  preferences and quiet hours. Email only sends.
- Urgent and bulk messages use separate queues.
- Support routes tickets to the right office and owns reports of abuse.

## Group E: store, inventory, payments, invoice, ledger, marketing (2026-12-11)

### Decisions (chosen by the project owner)

- The platform earns 10% on every book sold, membership sold and donation.
  It is added on top of the seller's price and paid by the customer: a book
  priced 1,000 costs 1,100.
- The seller's price can be split between library and author by agreement.
- Digital books can be refunded within 7 days if less than 10% was read.
- Printed books are collected from a branch for now.
- The seller's share covers the payment provider's fee.
- Libraries and authors can both receive donations.

### Proposed (not agreed)

- One checkout becomes one order per seller.
- Authors sell digital books only until delivery is added.
- Customers see the full price, including the 10%, from the start.
- A refund returns the 10% too.
- Both sides accept a split agreement. Each order saves a copy of the split,
  so later changes do not affect past sales.
- Money is stored as whole numbers in the currency's smallest unit.
- Digital purchases start on the website, because app stores charge
  commission on digital sales inside mobile apps.
- Checkout holds stock for 15 minutes.
- Payments owns one-off payments, both subscriptions, refunds and payouts.
  It never stores card details.
- The ledger is double-entry and append-only.
- Invoices have sequential numbers and are stored through Files.
- Whoever creates a discount pays for it.

### Explicitly open questions

- Whether the 10% applies to lending licences sold to libraries

## Group F: analytics, recommendations (2026-12-11)

### Decisions (chosen by the project owner)

- Authors see totals only, never individual readers.

### Proposed (not agreed)

- Analytics only listens to events. Readers, authors, libraries and the
  platform each get their own dashboard.
- Recommendations favour books from the reader's own libraries, explain each
  suggestion, and label paid placements.
- Children only get age-appropriate suggestions.

## Data (2026-12-11)

### Decisions (chosen by the project owner)

- `books` uses PostgreSQL instead of the MongoDB proposed earlier, because
  approvals, rights and library isolation need strict rules. Flexible fields
  use JSONB.
- Account deletion waits 30 days, then erases personal data. Financial
  records stay as long as the law requires, without the profile.

### Proposed (not agreed)

| Database | Services |
|---|---|
| PostgreSQL | auth, users, library (with PostGIS), books, authors, files, media, borrow, awards, room, video, voice, email, support, store, inventory, payments, invoice, ledger, marketing, analytics, audit |
| MongoDB | chat, notes, reading, notification, recommendations |
| Redis | gateway |
| Tantivy index | search |

- Every record has a UUIDv7 ID and UTC timestamps. Library-owned records also
  carry a tenant ID.
- Services that publish events have an outbox table, and services that
  consume them record processed event IDs.
- `books` stores details only. The file itself is in the S3 bucket, its
  address is in `files`, and `books` keeps the file ID.
- `books` tables: `books`, `book_formats`, `book_contributors`,
  `book_rights`, `book_approvals`. ISBN belongs to a format, not a book,
  because each format has its own.

## Communication (2026-12-11)

Diagrams of every system, flow and state: `mock-ups/system-map.html`.

### Decisions (chosen by the project owner)

- RabbitMQ is the job queue.
- Every API is versioned: REST paths, Kafka events and RabbitMQ jobs.

### Proposed (not agreed)

- REST versions go in the path, such as `/v1/loans`. Event and job versions
  go at the end of the name, such as `borrow.loan.started.v1`.
- A new version is made only for a breaking change. Adding an optional field
  is not breaking and keeps the version.
- When a version changes, the old one keeps working for at least 6 months
  and is marked deprecated. Responses carry `Deprecation` and `Sunset`
  headers, and the Gateway logs who still calls it.
- A publisher sends both versions of an event until every listener has moved
  to the new one.
- Kafka events and RabbitMQ jobs are defined in Protobuf, in `contracts/`.
  REST stays OpenAPI with JSON.
- Protobuf packages carry the version, such as `bibliotheca.borrow.v1`.
- CI runs `buf lint` and `buf breaking` on every change to `contracts/`, so a
  breaking change without a new version fails.
- Removed Protobuf fields are marked `reserved`; field numbers are never
  reused. Money and other fields where 0 means something use `optional`.
- REST when the caller needs an answer now; Kafka for facts that have
  happened; RabbitMQ for one job done by one worker.
- Event names follow `service.thing.happened.v1`, such as
  `borrow.loan.started.v1`.
- Events carry IDs, not personal data, so erasing an account does not mean
  rewriting Kafka's history.
- Failed jobs retry with growing delays, then move to a dead-letter queue
  that alerts staff.
- REST: 2-second default timeout, idempotency keys on
  payments and orders, RFC 9457 errors, cursor pagination.

| Event | From | Main listeners |
|---|---|---|
| Account registered | auth | users, notification |
| Account suspended or deleted, family link changed | users | every service holding personal data |
| Library approved, licence lapsed | library | borrow, store, search, notification |
| Membership started or ended | library | borrow, analytics, notification |
| Book published or withdrawn | books | search, borrow, store, recommendations |
| Loan started, book returned, hold ready | borrow | notification, search, analytics |
| Daily reading completed | reading | awards, analytics, recommendations |
| Payment succeeded, failed or refunded | payments | store, library, ledger, invoice |
| Order completed | store | inventory, analytics, recommendations |
| Content reported | support | notification |

## Security and privacy (2026-12-11)

### Decisions (chosen by the project owner)

- MFA is required for staff, library owners, librarians and authors, and
  optional for readers.
- Authors choose whether their books are copy-protected. Protected books open
  on up to 5 devices per reader.
- An `audit` service keeps an append-only record of sensitive actions.

### Proposed (not agreed)

- Passwords hashed with Argon2id. Access tokens last 10 minutes; refresh
  tokens change on every use.
- Every service checks role and ownership, and denies by default. The Gateway
  check is never the only one.
- Services authenticate to each other, and Kubernetes allows only the
  connections each one needs.
- Protected books are encrypted with Readium LCP.
- Uploads are checked for type and size and virus-scanned before use.
- Secrets never go in Git.
- Moderation: report, review, then warn, hide, suspend or ban, with one appeal
  to a different reviewer.
- Users can download their data. Support access to a library's data is
  approved, time-limited and logged.

## Clients and design (2026-12-11)

### Decisions (chosen by the project owner)

- Design is handed to an outside designer, using `design-brief/`. The HTML
  mock-ups are no longer being worked on; they stay only as a rough reference.

- Clients are separated by audience, as 11 apps: `admin`; `web/main`,
  `web/user`, `web/library`, `web/author`; and `user`, `library` and `author`
  apps under both `mobile` and `desktop`.
- `web/main` is the company's website and marketing site.
- Readers, libraries and authors can each do the same things on every device.
- Readers' notes work on the web, tablets and wide folding phones.
- `web`, `mobile` and `desktop` each have a `shared` folder.
- The look is warm like an old library, but modern. The
  interface uses glass panels and a modern software-product style. Mock-up:
  `mock-ups/mockups.html`.

### Proposed (not agreed)

- One login works across every app.
- One set of design tokens covers colours, type and spacing in every client.
- Every screen meets WCAG 2.2 AA.
- The book reader offers light, dark and sepia themes, adjustable text, a
  dyslexia-friendly font and read-aloud.

### Explicitly open questions

- How to sell inside mobile apps, where app store fees may exceed the 10%

## Heavy workloads and Rust engines (2026-12-11)

### Decisions (chosen by the project owner)

- A service can be written in any language. Services share only what is in
  `contracts/`.
- Tooling outside `services/` can use another language, such as Go.
- `scripts/` is written in Go.
- No TypeScript anywhere in the project.

### Proposed (not agreed)

- Rust engines, each run as a RabbitMQ worker so bursts form a queue instead
  of a spike:
  - `media`: converts audio and video for streaming. ffmpeg does the
    conversion; Rust controls it and packages the output.
  - `search`: indexing and queries, built on Tantivy.
  - The similar-text check for authorship, run when a book is submitted.
  - `files`: type checks, virus scans, reading EPUB and PDF files, and
    Readium LCP encryption.
  - Bulk catalogue import from CSV and MARC files.
- Calls (`video`, `voice`) use an existing media server, such as LiveKit or
  mediasoup, instead of one built in-house.
- The Gateway starts with an existing proxy, such as Envoy. Rust (Pingora)
  only if that proves too slow.
- `chat` stays in Java, using virtual threads for many open connections.
- `translations`, `recommendations` and read-aloud stay in Python; their load
  is on graphics processors, not the main processors.


## Apps and account types (2026-12-14)

### Decisions (chosen by the project owner)

- The 11 audience apps are replaced by five apps:
  - a marketing website, separate from the web app;
  - one Bibliotheca app on web, desktop and mobile, used by every account
    type;
  - a staff admin app, separate and internal only.
- The desktop app reuses the web app's designs.
- There are four account types: reader, author, library and school. Each has
  its own interface, navigation and features inside the one app.
- Tenants are organisations only: authors, libraries and schools. Readers are
  users who join tenants.
- One sign-in per person, with an account switcher between roles.

### Proposed (not agreed)

- Client folders: `clients/marketing`, `clients/web`, `clients/admin`,
  `clients/mobile`, `clients/desktop`. The per-audience folders are removed;
  each app keeps account types as feature modules.
- The staff admin runs on its own domain with extra access limits.
- The marketing site renders on the server for search engines.

## Schools (2026-12-14)

### Decisions (chosen by the project owner)

- Schools are a standalone account type and ship in release 1.
- They cover primary schools, secondary schools and universities.
- School roles: school admin, school library, teacher, student, parent.
- Teachers assign books to classes, with due dates, and add class materials.
- Parents see the books and materials assigned to their children.
- Every book in the school library can be reached from the app, as a soft
  copy (opened in the app) or a hard copy (collected from the school library).
- No app can print a book or material.
- Everyone has one account. Students with email join by invite, or by
  activating a membership the school offers through a notification.
- Primary pupils' accounts are created by the school from its class list.
  Pupils sign in with a school code and a QR card or picture password, and a
  parent is invited to link the account.
- Student accounts are managed by the school for the length of the
  membership.
- A school can transfer a student's profile to another school on request.
- A graduated student shows as graduated and loses class licences,
  membership, classes and every other student privilege. The school keeps a
  record that they attended.
- The account and personal notes stay with the person; for a child, with the
  parent.
- Parent access at university is optional and set by the school.
- Schools have reports, class licences, assigned reading, classes and rules.
- In release 1, teachers upload documents, e-books and links. Video and audio
  uploads come with the rich media batch.

### Proposed (not agreed)

- A new service, `classroom`, owns levels, classes, enrolments, assigned
  reading, class materials, school rules and school reports. Schools reuse
  `library` for registration and the school library, `borrow` for lending,
  and `store` for class licences.
- A school is a tenant of type `school`; a library is a tenant of type
  `library`. Both share the tenant model in `library`.
- Soft copies need digital rights, a class licence, or a public-domain or
  open licence.
- Teachers confirm "I have the right to share this" on every upload; staff
  can take material down.
- University parent access also needs the student's agreement.
- School admins and teachers must use two-step sign-in.
- Screenshots are blocked where the device allows (Android); protected
  material carries a light watermark with the reader's name.
- Teachers see progress only on books they assigned.
- School plans are priced per enrolled student, per term or year, in bands.

## Integrations (2026-12-14)

### Decisions (chosen by the project owner)

- Libraries get a public API and webhooks.

### Proposed (not agreed)

- A new service, `integrations`, owns API keys, webhook subscriptions,
  signed deliveries with retries, and the delivery log.
- Available on the Growth and Network library plans, with rate limits per plan.
- Public API docs are generated from the OpenAPI specs.

## Release plan (2026-12-14)

### Decisions (chosen by the project owner)

- The product ships in batches; release 1 holds the basics, including
  schools.

| Batch | Contents |
|---|---|
| Release 1: Core | Accounts, two-step sign-in, account switcher, staff admin, libraries and membership, print lending, digital reading, notes, offline, search, reviews and ratings, low-data mode, alerts when available, authors publishing, store and payments, one-copy and class licences, schools, families, notifications, accessibility, basic dashboards |
| Batch 2: Community | Book clubs, messages, chapter discussions |
| Batch 3: Money and growth | Pay-per-read and whole-library licences, sponsored memberships, gifting, pre-orders, discount codes, badges and challenges |
| Batch 4: Library and integrations | Room booking, stocktake, kiosk, impact reports, public API and webhooks |
| Batch 5: Rich media | Audiobooks, video books, teacher video and audio, calls, live events, captions |
| Batch 6: Intelligence | Recommendations, translation, text recognition for rare works, automatic similar-text check |
| Later | Referrals, delivery of printed books |

- In release 1, staff check new books by hand. The automatic similar-text
  check arrives in batch 6.

### Proposed (not agreed)

- Release 1 services: `gateway`, `auth`, `users`, `library`, `membership`,
  `books`, `authors`, `borrow`, `files`, `reading`, `notes`, `search`,
  `store`, `inventory`, `payments`, `invoice`, `ledger`, `notification`,
  `email`, `support`, `audit`, `classroom`, basic `analytics`.

## Pricing (2026-12-14)

### Proposed (not agreed)

Full detail: design doc, tab "2. Pricing and money".

- Library plans by active members: Community (free, up to 300), Starter,
  Growth, Network. Prices not decided.
- Service fee added on top, paid by the buyer: 10% for authors and the
  Community plan; 6%, 4% and 3% for Starter, Growth and Network.
- No platform fee on donations or fines; an optional tip on donations.
- E-book licences: one copy, pay per read, whole library; class licences for
  schools. The service fee applies to licences.
- Seller earnings are held until the refund window ends, then paid weekly.

## Service homes for new features (2026-12-14)

### Proposed (not agreed)

| Feature | Service |
|---|---|
| Library plans and active-member count | `library` |
| Licence sales | `store` |
| Licence seats and queues | `borrow` |
| Sponsored memberships | `membership` |
| Reviews and ratings | `books` |
| Alerts when a book is available | `borrow`, sent by `notification` |
| Classes, assigned reading, class materials | `classroom` |
| API keys and webhooks | `integrations` |

## Housekeeping

- Remove "Whether the platform takes a commission" from the open questions
  under "Tenancy and authors": the 10% is decided.
- Remove the empty "Explicitly open questions" heading under "Purpose, users
  and revenue".
- `docs/design-brief/` and its PDF are replaced by the shared design doc.

## Pricing decisions (2026-12-20)

### Decisions (chosen by the project owner)

- The service fee drops as a library's plan grows: 10% for authors and the
  Community plan, 6% Starter, 4% Growth, 3% Network. It is still added on
  top and paid by the buyer.
- Donations carry no platform fee. Donors can add an optional tip.
- Authors' e-books open under licence types instead of "unlimited by
  default": one copy, pay per read, whole library, and class licences for
  schools. A library's own digital books still open with no waiting.

### Explicitly open questions

- The launch country, currency and payment provider

## Scaffolding (2026-12-24)

### Decisions (chosen by the project owner)

- Java services build with Gradle and the Kotlin DSL (`build.gradle.kts`).
- Scaffold every folder: all five clients, all 33 services (release 1 and
  batches 2 to 6), `contracts/`, `deploy/`, `infra/` and `scripts/`.
- Each service and app is a runnable shell: it starts, answers `/healthz`
  and `/readyz`, sends telemetry, has its layers, `Makefile`, `Dockerfile`,
  `.env.example`, `README.md`, `PERSONAL_DATA.md` and one passing test. No
  business logic yet.
- `deploy/` and `infra/` stay provider-neutral until the cloud provider is
  chosen: Helm charts, values per environment and Argo CD apps in `deploy/`;
  an OpenTofu layout with a local cluster only in `infra/`.

### Proposed (not agreed)

Choices the scaffold made so it could run. Each can change cheaply now.

- **Versions:** Spring Boot 4.2, Gradle 9.9 (wrapper committed), Kotlin 2.5,
  Compose Multiplatform 1.13, AGP 9.5, Next.js 16 with React 19, Tauri 2.13,
  Rust edition 2024, Python 3.13+, Go 1.26, Envoy 1.40.
- **Java:** google-java-format through Spotless; Testcontainers for the
  health test; Flyway runs at start-up until a migration job exists; the
  OpenTelemetry Java agent is added in the `Dockerfile`.
- **Python:** FastAPI with uvicorn, uv for dependencies, Ruff and strict
  mypy.
- **Rust:** axum for the probe server in `search` and the workers. The Rust
  and Python shells log JSON but do not send traces yet.
- **Workers:** `services/books/workers`, `services/files/workers`,
  `services/media/audio` and `services/media/video`, each its own crate.
- **Gateway:** routes every release 1 resource in `docs/SERVICES.md` to its
  owner; checks JWTs early but lets requests without a token through; drops
  trace headers from public clients. Five resource names are claimed by two
  services (open question 27).
- **Web clients:** components in `.jsx` files; ESLint with the Next.js
  rules (these include jsx-a11y), Prettier, Vitest and Testing Library;
  `clients/web` is a static export, `marketing` and `admin` are standalone
  servers; design tokens copied into `clients/shared/design-system` until
  the Style Dictionary build exists.
- **Mobile:** minimum Android 8.0 (API 26), compile SDK 37.1; the iOS
  Xcode project is still to be made on a Mac.
- **Contracts:** Protobuf messages for every release 1 event and job, one
  `events.proto` and `jobs.proto` per owning service; a shared `Money`
  message; OpenAPI 3.1 skeletons with shared problem-details and paging
  components; Redocly for OpenAPI lint.
- **Deploy:** one shared Helm chart; per-service and per-environment values;
  one Argo CD ApplicationSet per environment, driven by the image-tag files
  CI writes; staging syncs automatically, production by hand; services run
  as non-root with a read-only file system and a default-deny ingress
  network policy.
- **Infra:** the `tehcyx/kind` provider for the local cluster; module
  placeholders for network, cluster, database, object storage and DNS.
- **CI:** one GitHub Actions workflow per service, worker and client,
  filtered by path and calling a reusable workflow per language; actions
  pinned by major version until they are pinned by commit SHA.
- **Placeholders to fill:** `OWNER` in the image registry and Argo CD
  repository URL; SeaweedFS stands in for object storage locally (open
  question 17).

### Explicitly open questions

- The cloud provider (open question 16) is still not chosen.
- Resource names claimed by two services (open question 27).

## Build approach (2026-12-25)

### Decisions (chosen by the project owner)

- Services are built in the order of the roadmap's release 1 slices (0 to
  13), not one whole service at a time.
- One branch per service per slice. The branch holds only what that slice
  needs from the service; large services come back in later slices.
- Slice 0 decisions, as proposed in `docs/BUILD_PLAN.md`:
  - A: one shared, versioned Java library in `services/platform/` for
    plumbing only (ADR 0020).
  - B: the tenant is carried in the token's `tenant_id` claim.
  - C: rate-limit headers are `X-RateLimit-*`, as Envoy sends them.
  - D: requests without a token are limited to 600 a minute per IP address.
  - E: if the rate-limit service is down, requests are let through.

### Proposed (not agreed)

- What each slice builds in each service, branch names
  (`feat/s<slice>-<service>`) and the order inside a slice: see
  `docs/BUILD_PLAN.md`.
- Decisions F to J listed in `docs/BUILD_PLAN.md` (how verification links
  reach `email`, scheduled work, the home for shelves, object storage
  locally, a fake payment provider).
- Publishing the shared Java library to GitHub Packages (ADR 0020).
- Gateway header names for verified claims: `x-account-id`, `x-tenant-id`.
- Gateway (`feat/s0-gateway`): Envoy's own rate-limit service
  (`envoyproxy/ratelimit`) with Redis; the gateway's own errors carry
  `requestId` in place of `traceId`; its access log leaves out the IP
  address, user agent and query string; its tests are in Go, in
  `services/gateway/test/`, and need only Docker.
- Platform library (`feat/s0-platform`, version 0.1.0): each part switches
  on only with the matching Spring Boot starter; its tables
  (`platform_outbox`, `platform_processed_events`) have their own Flyway
  history and run after the service's migrations; the envelope is read
  from the Protobuf bytes, so the library holds no generated contract code;
  one replica relays the outbox at a time (an advisory lock) to keep order;
  sent outbox rows kept 7 days and processed event IDs 35 days; tokens need
  a configured audience, a UUID `sub` and, if present, a UUID `tenant_id`;
  unexpected errors are logged by exception class only, because messages
  can quote personal data.
- The row-level security pattern in `docs/DATA_MODEL.md` now forces the
  policy on table owners and treats an unset tenant as no rows.

### Audit (2026-12-26)

Decisions (chosen by the project owner):

- Services send sensitive actions as one shared event,
  `audit.action.recorded.v1`, through their outbox. `audit` does not listen
  to other services' domain events.
- Audit records hold reason codes only. A free-text reason stays in the
  service that owns it.
- `GET /v1/audit-events` is built in slice 0 and needs a role in the token.

Proposed (not agreed):

- The role is `audit.read`, in a `roles` claim that lists strings.
- Audit records have no row-level security: they belong to the platform,
  and staff read them across tenants.
- The database refuses updates and truncation, and deletes only records
  older than 7 years.
- An invalid event is skipped, logged by position and rule, and counted for
  an alert. Other failures are retried until they succeed, 1 second
  doubling to 1 minute.
- An account ID in an audit record is kept for 7 years after the account is
  erased. Needs legal advice before launch.
- Monthly partitions for `audit_records` once volume needs them, so old
  records can be removed by dropping a partition.

### Local cluster (2026-12-28)

Decisions (chosen by the project owner):

- The local cluster runs its dependencies as plain manifests from the
  official images, not operators or third-party charts: lighter on a
  laptop.
- Traces are viewed in Grafana with Tempo.
- Delete the local cluster when work stops (`make -C infra local-down`).

Proposed (not agreed):

- One PostgreSQL server locally, with a database and role per service.
- Grafana on port 3300, leaving 3000 and up to the web clients' dev
  servers; Kafka reachable from the host on 9094 for local tools.
- `auth-dev`, a stand-in serving a local key set at `auth:8080/v1/jwks`,
  until `auth` is built in slice 1. The signing key stays on the developer's
  machine.
- `/v1/audit-events` was routed in the public gateway until the admin
  gateway took it over in slice 2.
- The collector deletes callers' addresses, user agents and query strings
  from spans.
- CI builds the local cluster and runs the smoke test on pull requests that
  change what it deploys.

### auth, slice 1 (2026-12-29)

Decisions (chosen by the project owner):

- `feat/s1-auth` is one branch, written and pushed one piece at a time.
- Decision F: verification and reset links reach the person through a
  direct call from `auth` to `notification`; events carry only IDs.
- The breached-password check uses the Have I Been Pwned range API.
- Signing keys and authenticator secrets are stored in `auth`'s database,
  encrypted under a master key from a Secret (ADR 0021).

Proposed (not agreed):

- Keys are RS256, 2048 bits. A new key is published a day before it signs;
  the old one stays published a day after it stops. The key set is cached
  for 5 minutes.
- If the breached-password API is down, sign-up goes on without the check.
- Sign-up and link requests answer 202 whether or not the address has an
  account; the owner of a taken address is told by email.
- Passwords are 10 to 128 characters, normalised with NFKC; Argon2id with
  OWASP's first settings. Verification links last 24 hours and work once.
- `notification`'s internal API for secret links:
  `POST /v1/internal/account-messages` (ADR 0022 records the decision).

- Sign-in throttling: 10 failures for one address in 15 minutes lock it for
  15 minutes, counted per address whether or not it has an account.
- Sessions end after 30 days unused or 90 days in all; a reused refresh
  token ends its session. Token claims `sid`, `email_verified` and `amr`.
- `auth.session.started.v1` (account and session IDs) for the "new
  sign-in" message.
- The gateway routes `auth`'s paths (it had none for sign-up, links,
  resets, tokens or the key set). `/v1/devices` goes to `notification`
  (push devices), since `auth` lists sign-in devices under `/v1/sessions`:
  one of the five shared names in open question 27 is settled.
- `make -C contracts names` also checks that the gateway routes every
  public path in the OpenAPI contracts to the service that owns it, and no
  `/internal` path at all.
- Two-step sign-in: sign-in answers 202 with a 5-minute challenge, and
  `POST /v1/sessions/two-step` finishes it. Ten backup codes. Audit actions
  `auth.mfa.enabled`, `auth.mfa.disabled`, `auth.backup-codes.replaced`.
- Password reset: a 30-minute link, working once. A reset ends every
  session and lifts a sign-in lock, but leaves two-step sign-in on.
  notification gets two more message types, `reset_password` and
  `password_changed`. Audit action `auth.password.reset`.
- Sessions and devices: the client app names its device at sign-in
  (`device_name`, at most 60 characters). auth keeps no IP address or raw
  user agent. A person can sign out one session or every other one.
- Account switcher: `auth` keeps a copy of role grants from `users`'
  events. `PUT /v1/sessions/current/tenant` makes the session act for a
  tenant; its tokens carry `tenant_id` and `roles`, read again at each
  refresh. Every tenant role needs two-step sign-in (this goes further
  than ACC-03, which is only proposed for school admins and teachers).
  Audit action `auth.staff.signed-in`.

Explicitly open questions:

- How a suspension ends: `users` has no event for lifting one, so `auth`
  keeps a suspended account locked out. An event such as
  `users.account.reinstated.v1` is needed with appeals (slice 11).

### users, slice 1 (2026-12-29)

Decisions (chosen by the project owner):

- A person's email address is kept only in `auth`. `notification` asks
  `auth` for it when it sends; `users` does not keep it (ADR 0023).

Proposed (not agreed):

- `feat/s1-users` is written and pushed one piece at a time, as `auth` was.
- `users` makes the person on `auth.account.registered.v1`, or on the
  first call to `/v1/me` if the event is late. A deleted account keeps its
  `accounts` row (IDs, status and dates only), so it is never made again.
- The profile is `display_name` (1 to 80 characters), `language` (a BCP 47
  tag) and `country` (ISO 3166-1 alpha-2), all optional.
- Preferences that follow the person to every device: `low_data_mode`
  (RD-10), and `theme`, `text_size`, `dyslexia_font` and `reduce_motion`
  for the reader (RD-03). Privacy settings wait until a requirement names
  them.
- `PATCH /v1/me` and `PATCH /v1/me/preferences` take JSON Merge Patch and
  refuse unknown fields.
- Account deletion is `/v1/me/deletion` (`POST` to ask, `GET`, `DELETE` to
  cancel). An hourly sweep erases accounts whose wait is over and
  publishes `users.account.deleted.v1`. Audit actions
  `users.account.deletion-requested`, `users.account.deletion-cancelled`
  and `users.account.erased`.
- Role grants wait for `feat/s2-users`, as the build plan has them: nothing
  in slice 1 grants a role, and `auth`'s `GET /v1/me/roles` already serves
  the account switcher from its copy.

Explicitly open questions:

- Erasure is announced twice in the contracts: the event
  `users.account.deleted.v1` and the job `users.erasure.requested.v1`. A
  job on a queue reaches one worker, not every service, and the platform
  library has no outbox for RabbitMQ yet. Proposed: keep the event only,
  and remove the job from the contracts.

### notification, slice 1 (2027-01-01)

Decisions (chosen by the project owner):

- Services prove who they are with tokens from `auth`, each with its own
  secret (ADR 0024).

Proposed (not agreed):

- `feat/s1-notification` is written and pushed one piece at a time.
- Service tokens: `auth` signs its own, for one minute, with the called
  service as `aud` and `auth` as `sub`. The platform library opens
  `/v1/internal/**` only to listed callers.
- `auth` calls `notification` in the background, so the time an answer
  takes does not show whether an address has an account. A failed call is
  counted and not retried (ADR 0022).
- Email jobs go to `email.send.requested.v1.urgent` or `.bulk`, and carry
  the address, a template code, a language and, for some, the link.
- The inbox keeps a type and IDs, never text, for 90 days. "Mark all as
  read" names the newest message the person saw, so later ones stay unread.
- Repeated events are caught by a unique index on the event ID, not a
  processed-events collection: the platform library's needs PostgreSQL.
- Preferences are one switch for push and one for email, for optional
  messages, plus quiet hours in a named time zone. Choices per kind of
  message wait until a slice has optional messages.
- The app makes its own device ID when installed and registers at each
  start. A device belongs to whoever registered last, for shared phones,
  and is dropped after 270 days without registering. Push tokens are never
  returned.
- The "new sign-in" email goes only to a verified address, because until
  then it may be a stranger's. It carries the event's ID, so the `email`
  service can send a repeat once.
- `auth` keeps hashes of the secrets, a list of who may call whom, and
  accepts two secrets at once while one replaces the other.
- Quiet hours hold every push until they end, required ones too. Email and
  in-app messages are silent and never wait.

Explicitly open questions:

- Which language does a message use? The person's language is in `users`;
  until this is settled, every email is in English.

### email, slice 1 (2027-01-01)

Proposed (not agreed):

- Sends over SMTP, so Resend and Mailpit need no separate code. Resend's
  SMTP takes an idempotency key, good for 24 hours.
- One retry queue per wait, and a dead-letter queue for each of the urgent
  and bulk queues. Dead jobs hold an address, so they go after 7 days.
- A job whose address the provider refuses is dropped, not kept for staff.
- The delivery history never holds the address, and is kept 90 days.
- `email.delivery.failed.v1` carries the delivery, the account, the
  template and a reason code. Nobody listens yet.
- The words of each email are plain files in the service, written in simple
  English by Claude. The designer's layout and the final words come later.

Explicitly open questions:

- What domain do emails come from? Resend must verify it first. The owner
  has no domain yet and expects to use a subdomain of it when there is one
  (2027-01-01). Until then email goes only to the local mail catcher.
- Should a retry stop once the link in the email has expired? A reset link
  lasts 30 minutes, but the last try is about 7 hours later.
- Resend accepts an email before the mailbox does. Later bounces reach us
  only by its webhooks, which are not built.

### gateway, slice 1 (2027-01-01)

Proposed (not agreed):

- The gateway refuses a token whose `aud` is not `bibliotheca`, so a
  service's own token (ADR 0024) opens nothing from outside.
- It answers 401, as for any bad token.
- CORS and the `iss` check wait until the domains are chosen.

### gateway, slice 2: the admin gateway (2027-01-02)

Proposed (not agreed):

- Platform staff work through the admin gateway only (ADR 0026). The public
  gateway refuses their token, except to switch back, renew or sign out.
- The addresses allowed in are a list for each environment: the office or
  VPN. None is chosen yet, so staging and production start closed.
- On the local cluster it answers at port 8081.

### books, slice 3 (2027-01-02)

Proposed (not agreed):

- A book needs only a title as a draft. Publishing needs a language, an age
  rating and a format.
- Age ratings are 0, 7, 12, 16 and 18: the youngest age a book suits.
- An ISBN is stored as 13 digits and is in a catalogue once.
- Once readers saw a book, its formats stay and it cannot be deleted,
  because loans and purchases point at it.
- A change to a published book sends `books.book.published.v1` again. The
  books events carry the book's version, because Kafka does not order one
  topic against another.
- ISBN look-ups ask Open Library without saying who asks. It wants a contact
  address from sites that ask often: decide which before launch.
- Imports move to `feat/s3-books-workers`: how a worker hands rows back is
  decided with it.

### library for search and lending, slice 3 (2027-01-02)

Proposed (not agreed):

- `library.tenant.changed.v1` says only which organisation changed. `search`
  then reads its public page, so a name or place never travels in an event.
- `borrow` and `membership` read loan rules, the plan and branches from
  `library` when they need them (`GET /v1/internal/tenants/{id}`). This
  answers how `borrow` gets the loan rules.

### borrow, slice 3 (2027-01-02)

Proposed (not agreed):

- A barcode has 1 to 64 printable ASCII characters, which is what common
  library labels hold. It is unique in an organisation, not across the
  platform.
- Staff set a copy to available, lost or damaged. Lending sets the other
  statuses, and a copy that is reserved or on loan cannot be changed or
  removed.
- A removed copy keeps its record, because past loans point at it.
- A copy is added only when `books` and `library` both answer. When one does
  not, nothing is kept and the answer is 503.

### web sign-in (2027-01-01)

Decisions (chosen by the project owner):

- The web app keeps sign-in tokens on its server. The browser holds only a
  session ID, in a cookie page scripts cannot read (ADR 0025).

Proposed (not agreed):

- The Next.js server keeps the tokens, in Redis. Details are in ADR 0025.

### Remember this device (2027-01-01)

Decisions (chosen by the project owner):

- After a two-step sign-in, a person can choose to have the device
  remembered. For 30 days, signing in there needs only the password.
- A password reset, or turning two-step sign-in off, forgets every device.
- Staff of libraries and schools, and authors, always need a code.
- Turning two-step sign-in on asks for the password again, so a stolen
  access token cannot lock the owner out.
- Backend only for now. The web app is not to be built yet.

Proposed (not agreed):

- "Staff" means anyone with a role in an organisation, whatever they sign
  in to do.
- The 30 days count from the code, not from the last sign-in.
- "Sign out everywhere else" also forgets every device.

### Security testing of slice 1 (2027-01-01)

The owner asked for every API to be attacked, and for the bugs to be fixed.
The worst were account takeover by signing up with someone else's address,
endless guessing of two-step codes, a refresh token that worked many times
at once, flooding a mailbox, and `auth` running out of memory.

Proposed (not agreed):

- The limits in `SECURITY_AND_PRIVACY.md` dated 2027-01-01, a 256 KB limit
  on bodies at the gateway, and 20 push devices a person.
- A Java service gets 768 MB, with 40% for its heap. `auth` was measured at
  about 650 MB under load, and the old 512 MB limit killed it.

Known and accepted for now:

- An access token works until it expires, up to 10 minutes after sign-out
  or the loss of a role.
- Anyone can lock sign-in for an address for 15 minutes by guessing. A
  password reset lifts the lock.

### The `library` service (2027-01-01)

The owner asked for it next, backend only (`feat/s2-library`).

Proposed (not agreed):

- A registration is a draft until the person sends it. A person can have 5
  undecided ones at once.
- Platform staff need the `library.review` role. Nobody decides their own
  application. Saying no, or asking for more, needs a reason code and a
  reason.
- `library` accepts invitations, not `users`, because it owns them. It
  publishes `library.staff-invitation.accepted.v1`, and `users` gives the
  role when it hears that. The same for the owner's role, from
  `library.application.decided.v1`. So no service passes the secret link on.
- Owners invite managers and librarians; school admins invite school
  librarians and teachers. Nobody can invite a second owner yet.
- The limits on invitations and on exact places in
  `SECURITY_AND_PRIVACY.md`.
- Only the free Community plan can be chosen until payments are built.
- An erased person's unapproved applications go with them. An approved
  library stays.
- Changes to things people edit need `If-Match`, or the answer is 428.

Open questions:

- What happens to an approved library whose only owner leaves or is erased,
  and how a second owner is added.
- Changing a library's name or country after approval: does it need a new
  review?
- Plans for schools, and the member limits of Starter, Growth and Network.

### Roles in `users`, slice 2 (2027-01-01)

Proposed (not agreed):

- Platform staff belong to an organisation too: the platform's own, with the
  fixed ID `00000000-0000-7000-8000-000000000001`. So role events, the
  account switcher and two-step sign-in work for them unchanged.
- Platform roles for now: `staff.admin` (decides who is platform staff),
  `library.review` and `audit.read`. The setting `FIRST_PLATFORM_ADMIN`
  names the first administrator and is ignored once there is one.
- Owners give their own staff a second role directly. Anyone else is
  invited, so nobody is made staff without saying yes.
- Anyone can give up their own role, except the last owner.
- Managers can see the team. Only owners and school admins change it.

### Roles and service clients in `auth`, slice 2 (2027-01-01)

Proposed (not agreed):

- `auth` keeps an ended role for 90 days, so a late event cannot bring it
  back. Kafka does not keep two topics in order with each other.

### Messages from `library`, slice 2 (2027-01-01)

Proposed (not agreed):

- The answer to a registration is a required message, in the app and by
  email. It does not give the reason; the app does.
- An invitation email names the organisation and the role. A name with
  hidden or line-breaking characters is refused.
- Each internal path takes one service's token only: `auth`'s for account
  messages, `library`'s for invitations.
- The words of the four new emails (`services/email`, `templates/en`).

### Which services next (2027-01-01)

Decisions (chosen by the project owner):

- Build all the remaining Java services, one after another. The Rust and
  Python ones wait.

### The `files` service (2027-01-01)

The owner asked for it next, backend only (`feat/s2-files`).

Proposed (not agreed):

- A purpose decides who owns a file, its types and its size. There is one
  now: `library_document`, for `library`: PDF, JPEG or PNG, up to 10 MB.
- The limits, link times and keeping times in `SECURITY_AND_PRIVACY.md`.
- The file is copied before it is scanned, and the copy is what is scanned
  and kept.
- The scan worker has no database access. It answers through a queue,
  `files.scan-record.requested.v1`.
- The owning service claims a file when it starts to use it. Files nobody
  claims go after 30 days. Only the owning service deletes a claimed one,
  also when the uploader's account is erased.
- `files` asks the owning service each time a link is wanted, and never
  keeps the answer. Someone who may not have a file gets the same 404 as
  for a file that does not exist.
- `library` claims an applicant's documents when the application is sent.
  Until `files` has confirmed who uploaded a file, `library` lets nobody
  open it and never deletes it.
- Only the applicant and platform staff can open registration documents,
  not the library's other staff.
- Calling another service, with its token from `auth`, is part of the
  `platform` library (ADR 0020), because most services will need it.

Open questions:

- How long `library` keeps an applicant's documents after the decision.
- What happens to a file that is never scanned, such as one that always
  breaks the scanner. Today it waits, and a gauge shows the oldest wait.

### Contracts (2026-12-28)

Proposed (not agreed):

- A topic or queue name starts with the service whose package declares it,
  and carries that package's version. `push.send.requested.v1` became
  `notification.push.requested.v1`.
- An event name may leave out the thing when it is the service's own
  record: `invoice.issued.v1`, `membership.started.v1`.
- CI checks names in the contracts, the catalogue in
  `docs/EVENTS_AND_JOBS.md` and service code (`make -C contracts names`).

### Explicitly open questions

- The service that owns shelves (DIS-05) is not named in any doc.
- The service that runs scheduled work is not named in any doc.

