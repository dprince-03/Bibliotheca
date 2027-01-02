# Build plan

What gets built in which service, slice by slice, for release 1. Use it to follow the build: each row is one branch, and you can tick it when it is merged.

The slices and their order come from [ROADMAP.md](ROADMAP.md). The requirement IDs (ACC-01, LEN-03…) are in [REQUIREMENTS_FUNCTIONAL.md](REQUIREMENTS_FUNCTIONAL.md). Events and jobs are in [EVENTS_AND_JOBS.md](EVENTS_AND_JOBS.md).

## Progress

Updated 2027-01-01. Tick a row's **Done** box when its branch is merged.

| Branch | State | Notes |
| --- | --- | --- |
| `feat/s0-gateway` | Merged (PR #102) | `service gateway` passed in CI. The pull request also brought in this plan, ADR 0020 and the slice 0 decisions |
| `feat/s0-platform` | Merged (PR #103) | `services/platform`, version 0.1.0. Not tagged yet: tag `platform-v0.1.0` after `feat/s0-audit` merges, because that branch fixes the publishing step. CI builds services against the library in the same commit, so it does not wait for the tag |
| `feat/s0-audit` | Merged (PR #104) | 19 tests pass against real PostgreSQL and Kafka; CI passes. Also adds the `audit.action.recorded.v1` contract and fixes the library's publishing step |
| `chore/s0-local-platform` | Merged (PR #106; #105 went to `feat/s0-audit` first) | The local kind cluster, its dependencies, Tempo and Grafana, the gateway and `audit` on it, and the smoke test, which passes: slice 0's "done when" holds. Also fixes the Java Dockerfiles, which could not start the OpenTelemetry agent |
| `feat/s1-auth` | Merged (PR #109), pushed piece by piece (the owner's rule, 2026-12-29) | All seven pieces: signing keys, sign-up, sign-in, two-step sign-in, password reset, sessions and devices, the account switcher. 72 tests pass against real PostgreSQL and Kafka; CI passes. Also routes `auth`'s paths in the gateway and adds the gateway route check to `contractcheck`. Messages still go to a stand-in until `feat/s1-notification` |
| `feat/s1-users` | Merged (PR #111), pushed piece by piece | 1. People, profile and preferences: done. 2. Account deletion: done. Role grants move to `feat/s2-users`, where the plan already has them (proposed) |
| `feat/s1-notification` | Merged (PR #113), pushed piece by piece | 1. Messages from `auth` and service tokens: done. 2. Inbox, new sign-in and erasure: done. 3. Preferences and quiet hours: done. 4. Push devices: done. 5. Service tokens from `auth` (ADR 0024) and the "new sign-in" email: done |
| `feat/s1-email` | Merged (PR #114), pushed piece by piece | 1. Sending, retries, dead letters and history: done. 2. Erasure and clean-up: done |
| `feat/s1-gateway` | Merged (PR #115) | The gateway checks that a token is made for clients, so services' own tokens are refused. Checked against the real `auth`. CORS waits for the domains |
| `fix/s1-security-testing` | Merged (PR #116) | The slice 1 APIs attacked on a local copy, and the bugs fixed, each with a test. Findings are in `docs/plan.md` |
| `feat/s1-remember-device` | Merged (PR #117) | "Remember this device" for two-step sign-in, in `auth` only. The owner said not to build the web app yet (2027-01-01) |
| `feat/s2-library` | Merged (PR #118) | 1. Registration and decisions: done. 2. Branches, nearby libraries, loan rules, plans: done. 3. Staff invitations: done. Invitations are sent once `feat/s2-notification` and `library`'s secret in `auth` exist; roles are given once `feat/s2-users` does |
| `feat/s2-files` | Merged (PR #119) | 1. Uploads and scan answers: done. 2. Download links, claims and deleting: done. Files become ready once `feat/s2-files-workers` exists. Links work once `feat/s2-library-files` and `feat/s2-auth` do |
| `feat/s2-library-files` | Merged (PR #120) | Documents are claimed, opened by the right people and deleted. Needs `library` and `files` as service clients in `auth` (`feat/s2-auth`). Until `feat/s2-files-workers` exists no document passes its check, so no application can be sent |
| `feat/s2-users` | Merged (PR #121) | Owners and invited staff get their roles, and owners run the team. The first platform administrator comes from a setting |
| `feat/s2-auth` | Merged (PR #122) | `library` and `files` can call the services they need. Two-step sign-in for staff and one library per token were already built in slice 1 |
| `feat/s2-audit` | Skipped | `library`, `users` and `files` send their own audit events, and `audit` already keeps them |
| `feat/s2-notification` | Merged (PR #123) | Answers to a registration, and invitations by email. The words wait for the owner |
| `feat/s2-gateway` | Merged (PR #124) | The admin gateway, closed until each environment lists its addresses. Its domain is not chosen |
| `chore/s0-contracts` | Merged (PR #107) | The name check (`make -C contracts names`, in CI). It found one bad name, `push.send.requested.v1`, now `notification.push.requested.v1` |
| `feat/s3-books` | Merged (PR #125) | Books by hand and by ISBN, publishing and withdrawing. Imports come with their Rust worker |
| `chore/platform-kit` | Merged (PR #126) | Shared helpers and a test kit in the platform library, used by `books` |
| `feat/s3-library` | Merged (PR #127) | What search and lending need to know about an organisation |
| `feat/s3-borrow` | Written; pull request open | Copies, and how many are available at each branch |

**Next:**

**Slice 0 is done** (2026-12-28): the local cluster's smoke test, which checks its "done when", passes in CI.

1. Tag `platform-v0.1.0` to publish the library.
2. Slice 1 (accounts): the services are built; `feat/s1-web` and `feat/s1-mobile` are left. The owner said not to build the web app yet, and to work on the backend (2027-01-01). Each branch's pull request is merged before the next branch starts (the owner's rule, 2026-12-28).
3. The owner asked for all the remaining Java services, one after another, and to leave the Rust and Python ones for now (2027-01-01). On 2027-01-02 the owner said to stop once slice 3 is done, so slice 4 waits for the owner. The Rust and Python branches keep their place in the tables and are skipped.
4. Decisions G to J below are still open. None blocks slice 1.

**Left open on the gateway** (listed in `services/gateway/README.md`): CORS, the token issuer, trusted proxies per environment, per-tenant limits, and the admin gateway (slice 2).

## How the build works

- **Order (decided, 2026-12-25):** the roadmap's slices, 0 to 13. A slice is one journey someone can use end to end. It is tested before the next slice starts.
- **Branches (decided, 2026-12-25):** one branch per service per slice. The branch holds only what that slice needs from the service. A large service, such as `auth` or `borrow`, comes back on new branches in later slices. A small service, such as `email` or `audit`, may be finished on its first branch.
- **Branch names (proposed):** `feat/s<slice>-<service>`, such as `feat/s1-auth`. Work outside `services/` uses the same pattern: `feat/s1-web`, `chore/s0-local-platform`.
- **Order inside a slice (proposed):** contracts first, then the service that publishes an event, then the services that listen to it, then the clients.
- **What goes in each slice (proposed):** the tables below. Change them freely; they are a plan, not a decision.

### Every branch also does

These come from the per-service checklist in [SERVICES.md](SERVICES.md). They are not repeated in the tables.

- OpenAPI paths and Protobuf messages in `contracts/` for what the branch adds.
- Database migrations, with row-level security on every tenant-owned table.
- An outbox table if the service publishes, and a processed-events table if it listens.
- If the service holds personal data: listen to `users.account.deleted.v1` and erase it.
- If the branch adds a sensitive action: publish `audit.action.recorded.v1` through the outbox (docs/EVENTS_AND_JOBS.md).
- Tests from [TESTING.md](TESTING.md): unit, integration with Testcontainers, and a contract test per endpoint.
- Its gateway route, Helm values and runbook, updated if they change.

## Decisions needed before building

Each one blocks the slice shown. The owner decides. A to E were decided on 2026-12-25, as proposed.

| # | Question | Blocks slice | Proposal |
| --- | --- | --- | --- |
| A | Shared Java code (outbox relay, event consumer, problem details, token check): one shared library, or a copy in each service? | 0 | **Decided:** a small shared library in `services/platform/`, versioned (ADR 0020). Contracts stay language-neutral |
| B | Name of the token claim that carries the tenant | 0 | **Decided:** `tenant_id` (API.md) |
| C | Rate-limit headers: Envoy sends `X-RateLimit-*`, while `API.md` says `RateLimit-*` | 0 | **Decided:** `X-RateLimit-*`, as Envoy sends (API.md) |
| D | Rate limit for requests without a token | 0 | **Decided:** 600 a minute per IP address (API.md) |
| E | If the rate-limit service is down: let requests through, or refuse them | 0 | **Decided:** let them through, and alert (API.md) |
| F | How the verification and reset links reach `email` without putting the secret token in an event | 1 | **Decided (2026-12-29):** `auth` calls `notification` directly, through an internal API; events still carry only IDs. Until `notification` is built, `auth` uses a stand-in |
| G | Which service runs scheduled work (reminders, hold expiry, weekly payouts) | 5 | Kubernetes CronJobs that each service owns |
| H | Which service owns shelves (want to read, reading, finished) | 6 | `reading` |
| I | Object storage server (open question 17) | 2 | SeaweedFS locally, as the scaffold already does; the production choice stays open |
| J | Launch country, currency and payment provider (open question 1) | 7 | Build against a fake provider behind an adapter, and swap it in later |

## Slice 0: Platform foundation

**Journey:** a request reaches a service through the gateway and comes back, with one trace across both.
**Done when:** a request to the gateway reaches a service, the trace shows both hops, and a sensitive action lands in `audit`.

| Done | Branch | Service | What gets built |
| --- | --- | --- | --- |
| [x] | `chore/s0-local-platform` | `infra/`, `deploy/` | Local kind cluster with PostgreSQL, MongoDB, Redis, Kafka, RabbitMQ (plain manifests), the OpenTelemetry Collector, Tempo and Grafana (both decided 2026-12-28). The CI deploy check with the slice 0 smoke test |
| [x] | `feat/s0-platform` | shared Java code | Decided (ADR 0020): outbox relay, event consumer with processed events, problem details errors, token check, tenant context for row-level security |
| [x] | `feat/s0-gateway` | `gateway` | Trace headers removed before tracing starts. Verified claims passed to services as headers, with client copies removed. Rate limits per account and per IP address (Redis). Problem details for the gateway's own errors. Access log with no personal data. A real `make test` |
| [x] | `feat/s0-audit` | `audit` | Append-only table (the database refuses updates and deletes). Listens to `audit.action.recorded.v1`, which any service publishes (decided 2026-12-26). `GET /v1/audit-events` for the staff admin, with filters and cursor pagination. Kept 7 years |
| [x] | `chore/s0-contracts` | `contracts/` | `buf breaking` in CI against `main` (already there). The topic and queue naming check, also against the docs and service code |

## Slice 1: Accounts

**Journey:** a person signs up, verifies their email, signs in, sets up two-step sign-in, and switches between roles.
**Done when:** the acceptance test under "Accounts and identity" in REQUIREMENTS_FUNCTIONAL.md passes, apart from the parts that need later slices.

| Done | Branch | Service | What gets built |
| --- | --- | --- | --- |
| [x] | `feat/s1-auth` | `auth` | Sign-up with email and password (ACC-01). Email verification. Sign-in. 10-minute access tokens and refresh tokens. A key set endpoint with keys rotated every 90 days. Two-step sign-in with an authenticator app and backup codes (ACC-03, ACC-04). Password reset by a link that works once and expires in 30 minutes (ACC-05). Sessions and devices, with sign-out (ACC-06). A new token when switching roles (ACC-10). Refuses suspended and deleted accounts (ACC-12). Publishes `auth.account.registered`, `auth.session.started` |
| [x] | `feat/s1-users` | `users` | Creates the person on `auth.account.registered`. `GET/PATCH /v1/me`, profile, preferences. Account statuses (ACC-12). The roles a person holds, for the switcher (ACC-10). Account deletion: request, a 30-day wait, cancel, then `users.account.deleted` and the erasure job (ACC-07) |
| [x] | `feat/s1-email` | `email` | Works the `email.send.requested` job, with separate urgent and bulk queues. Sends through a provider adapter (Mailpit locally). Delivery history. Publishes `email.delivery.failed`. Probably finished in this branch |
| [x] | `feat/s1-notification` | `notification` | Decides who is told, on which channel and when. Preferences and quiet hours; required messages can't be turned off (NTF-02). Urgent and bulk queues (NTF-03). In-app inbox. Device registration for push. Messages for this slice: verify email, reset password, new sign-in |
| [x] | `feat/s1-gateway` | `gateway` | The real key set path from `auth`. CORS, if the domains are chosen |
| [ ] | `feat/s1-web` | `clients/web` | Sign-up, sign-in, two-step set-up, reset password, devices, account switcher |
| [ ] | `feat/s1-mobile` | `clients/mobile` | The same screens as web |

## Slice 2: Libraries

**Journey:** a library registers, staff approve it, and the owner sets up branches, staff and loan rules.
**Done when:** a registered library is approved in the staff admin, its owner invites a librarian, and the librarian signs in with two-step sign-in to that library only.

| Done | Branch | Service | What gets built |
| --- | --- | --- | --- |
| [x] | `feat/s2-library` | `library` | Library tenants. Registration with name, branches, location (PostGIS) and documents (LIB-01). Applications: approve, reject with a reason, or ask for more (LIB-02). Approval and plan as separate statuses (LIB-03). Plans as data, without billing (LIB-04). Branches, staff, roles: owner, manager, librarian (LIB-07). Staff invitations (ACC-09). Loan rules with defaults (LIB-08). Publishes `library.application.decided` |
| [x] | `feat/s2-files` | `files` | Upload records. Uploads go straight to object storage. Short-lived download links. Asks the owning service who may download. Publishes `files.file.ready`, `files.file.blocked` |
| [ ] | `feat/s2-files-workers` | `files/workers` (Rust) | `files.scan.requested`: virus scan, type and size checks. Answers with `files.scan-record.requested`; no database access. Takes hidden details, such as where a photo was taken, out of images (proposed) |
| [x] | `feat/s2-library-files` | `library` | Answers `files` about who may download a document, claims documents when an application is sent, and deletes them with it |
| [x] | `feat/s2-users` | `users` | Role grants for library staff, from `library.application.decided` (the owner) and `library.staff-invitation.accepted` (ACC-09; `library` takes the acceptance, proposed). Publishes `users.role.granted`, `users.role.revoked` |
| [x] | `feat/s2-auth` | `auth` | `library` as a service client that may call `notification` and `files`, and `files` as one that may call `library`. Staff tokens scoped to one library at a time. Two-step sign-in required for staff roles (ACC-03) |
| [x] | `feat/s2-audit` | `audit` | Probably nothing: `library` and `users` publish `audit.action.recorded.v1` for application decisions and role changes on their own branches. Kept until slice 2 confirms it |
| [x] | `feat/s2-notification` | `notification` | Messages: application decided, staff invitation (`POST /v1/internal/invitation-messages`, already in the contract) |
| [x] | `feat/s2-gateway` | `gateway` | The admin gateway: its own domain, behind an IP allowlist or VPN |
| [ ] | `feat/s2-admin` | `clients/admin` | Staff sign-in. The library application queue (ADM-02). The audit log view (ADM-04) |
| [ ] | `feat/s2-web` | `clients/web` | Library registration. Library settings: branches, staff, loan rules |

## Slice 3: Catalogue and search

**Journey:** a library adds books by hand, by ISBN or by import, and anyone searches across every library.
**Done when:** a library imports a few thousand books from CSV, and a signed-out visitor finds one with its availability per branch.

| Done | Branch | Service | What gets built |
| --- | --- | --- | --- |
| [x] | `feat/s3-books` | `books` | One catalogue per library (BOK-01). Books, formats, ISBN per format (BOK-02). Contributors, rights, age rating, accessibility details (BOK-03). Adding by ISBN look-up (Open Library first) or by hand, and imports (BOK-04). Statuses for library books (BOK-08). Withdrawing (BOK-09). Publishes `books.book.published`, `books.book.withdrawn` |
| [ ] | `feat/s3-books-workers` | `books/workers` (Rust), `books` | `books.import.requested`: CSV and MARC imports with a report per row, and `/v1/imports` in `books` |
| [x] | `feat/s3-borrow` | `borrow` | Copies per branch, each with a barcode and a status (BOK-05). Publishes `borrow.copy.availability-changed` |
| [x] | `feat/s3-library` | `library` | Publishes the library facts `search` needs: name, location, approval |
| [ ] | `feat/s3-search` | `search` (Rust) | Listens to `books.*`, `library.*` and copy availability. `GET /v1/search` and `/v1/suggest` with no token needed (DIS-01). Results grouped by ISBN with availability per format (DIS-02). Filters (DIS-03). Batch indexing job |
| [ ] | `feat/s3-web` | `clients/web` | Catalogue management for librarians. Import upload and report. Search page |

## Slice 4: Joining

**Journey:** a reader finds a library near them and joins a free plan.
**Done when:** a reader finds a library on the map, joins, and shows a scannable card.

| Done | Branch | Service | What gets built |
| --- | --- | --- | --- |
| [ ] | `feat/s4-membership` | `membership` | Free and paid plans defined by each library; one membership covers every branch (MEM-02). Payment comes in slice 7. A family plan switch (MEM-03); families come in slice 9. Joining one or more libraries (MEM-01). A card with a scannable code (MEM-04). Statuses (MEM-05). Cancelling (MEM-06, without the refund). Publishes `membership.started`, `membership.ended`, `membership.active-count.changed` |
| [ ] | `feat/s4-library` | `library` | Libraries near a place, for the list and map (MEM-01). Over the member limit: 60 days to move up, then new members wait (LIB-05) |
| [ ] | `feat/s4-notification` | `notification` | Messages: membership started and ended |
| [ ] | `feat/s4-web` | `clients/web` | Find a library (list and map), join, membership card |
| [ ] | `feat/s4-mobile` | `clients/mobile` | The same screens, with the card ready offline |

## Slice 5: Print lending

**Journey:** a member reserves a printed book, collects it at the desk, renews it and returns it.
**Done when:** a full loan runs at the desk with a USB scanner and a phone camera, and a copy can never be on two loans at once.

| Done | Branch | Service | What gets built |
| --- | --- | --- | --- |
| [ ] | `feat/s5-borrow` | `borrow` | Reservations at a chosen branch, first come first served (LEN-01). A collect code and window (LEN-02). Lending and returns by scan (LEN-03). One active loan per copy, enforced by the database (LEN-04). Renewals unless someone is waiting (LEN-05). Fines recorded, capped, never charged to children (LEN-07); paying them comes in slice 7. Undo within 2 minutes (LEN-10). Alerts when a wanted book is available (DIS-06). Only members may borrow. `Idempotency-Key` required on loans and returns. Publishes `borrow.loan.started`, `borrow.book.returned`, `borrow.hold.ready` |
| [ ] | `feat/s5-notification` | `notification` | Reminders before the due date, on it and when overdue (LEN-06). Hold ready. Available alerts. Push through FCM and APNs |
| [ ] | `feat/s5-search` | `search` | Live availability from loans and returns |
| [ ] | `feat/s5-web` | `clients/web` | The desk screen (USB scanner), with lending paused and shown when offline (LEN-08, LEN-09). The reader's reservations and loans |
| [ ] | `feat/s5-desktop` | `clients/desktop` | The desk screen in the desktop app |
| [ ] | `feat/s5-mobile` | `clients/mobile` | The desk with the camera. The reader's reservations and loans |

## Slice 6: Digital reading

**Journey:** a member opens their library's own e-book, reads, takes notes, goes offline and syncs.
**Done when:** a member reads on a phone offline, adds a highlight, and continues on another device from the same page with the highlight there.

| Done | Branch | Service | What gets built |
| --- | --- | --- | --- |
| [ ] | `feat/s6-borrow` | `borrow` | The access check, in the order in SYSTEM_DESIGN.md. A library's own digital books with no waiting (RD-01). Free reads: three in 21 days (RD-09). Up to 5 devices for protected books (RD-06) |
| [ ] | `feat/s6-files` | `files` | Digital book files. LCP licences, if the certificate is ready (open question 19) |
| [ ] | `feat/s6-files-workers` | `files/workers` (Rust) | `files.epub.inspect.requested`, `files.lcp.protect.requested` |
| [ ] | `feat/s6-books` | `books` | Libraries upload their own digital books (BOK-06) |
| [ ] | `feat/s6-reading` | `reading` | Reading position synced across devices (RD-04). Reading sessions and daily summaries. Shelves (DIS-05), if decision H agrees. Offline for 30 days (RD-05, open question 11). Publishes `reading.daily.completed`, `reading.book.finished` |
| [ ] | `feat/s6-notes` | `notes` | Highlights, notes and bookmarks tied to their place in the book (NOT-01). Private, and kept after a loan ends (NOT-02). Offline with sync (NOT-05). Export with APA and MLA citations (NOT-04) |
| [ ] | `feat/s6-web` | `clients/web` | The reader: themes, text size, dyslexia-friendly font, contents, search in book (RD-03). No printing (RD-07). Read-aloud with the device's voice (RD-12). Dictionary (RD-11). Low-data mode (RD-10). Notes beside the book (NOT-03) |
| [ ] | `feat/s6-desktop` | `clients/desktop` | The reader with offline downloads |
| [ ] | `feat/s6-mobile` | `clients/mobile` | The reader with offline downloads, screenshot blocking where allowed (RD-08), notes beside the book on tablets and folding phones |

## Slice 7: Money

**Journey:** paid memberships, buying books, donations, refunds and payouts.
**Done when:** a reader buys from two sellers in one payment, gets a refund, and each seller's payout and the ledger balance to the smallest unit.
**Blocked by:** decision J (the payment provider).

| Done | Branch | Service | What gets built |
| --- | --- | --- | --- |
| [ ] | `feat/s7-ledger` | `ledger` | Double-entry, append-only records. Balances. Listens to `payments.*` and `store.*` |
| [ ] | `feat/s7-payments` | `payments` | A provider adapter with a fake provider. Charges, subscriptions, refunds, provider webhooks. Payouts held until the refund window ends, then weekly (STO-07). Publishes `payments.payment.*`, `payments.subscription.*`, `payments.payout.*` |
| [ ] | `feat/s7-inventory` | `inventory` | Print stock per branch. Holds for 15 minutes at checkout (BOK-11). Publishes `inventory.hold.expired` |
| [ ] | `feat/s7-store` | `store` | Prices that already include the service fee (STO-01). A basket with several sellers and one order each (STO-02). The checkout saga. E-books open after payment; printed books are collected within 7 days (STO-03). Digital refunds (STO-04). Donations with an optional tip (STO-05). Income splits kept on each order (STO-08). Publishes `store.order.completed`, `store.order.refunded` |
| [ ] | `feat/s7-invoice` | `invoice` | Invoices and receipts with sequential numbers (STO-06). Publishes `invoice.issued`. Probably finished in this branch |
| [ ] | `feat/s7-membership` | `membership` | Paid plans charged through `payments`. Full refund within 48 hours if nothing was used (MEM-06) |
| [ ] | `feat/s7-library` | `library` | Billing for the library's own plan. A lapsed plan: 14 days' grace, then restricted (LIB-06). Custom staff roles on Growth and Network (LIB-09). Publishes `library.plan.changed`, `library.plan.lapsed` |
| [ ] | `feat/s7-borrow` | `borrow` | Paying fines. Opening bought e-books on `store.order.completed`. Restrictions on a lapsed library |
| [ ] | `feat/s7-admin` | `clients/admin` | Finance: revenue, payouts, refunds, with a second person for large refunds (ADM-03), ledger |
| [ ] | `feat/s7-web` | `clients/web` | Basket, checkout, donations, receipts. The mobile hand-off pages (STO-09) |

## Slice 8: Authors

**Journey:** an author passes the identity check, publishes a book, it is reviewed, and it sells and is licensed.
**Done when:** a new author publishes a book, staff approve it, and a library buys a one-copy licence that its readers queue for.
**Blocked by:** open questions 25 (SMS provider) and 26 (identity check provider).

| Done | Branch | Service | What gets built |
| --- | --- | --- | --- |
| [ ] | `feat/s8-authors` | `authors` | Author tenants and profiles (AUT-01). Checks in stages: email, phone and two-step sign-in; ID and selfie before the first book; bank and tax details before the first payout (AUT-02). Pen names, with the legal name seen by staff only (AUT-05). Claiming a profile (AUT-07). Publishes `authors.identity.verified`, `authors.identity.failed` |
| [ ] | `feat/s8-books` | `books` | Publishing in six steps that can be saved at any point (AUT-03). Staff review of every book, with a manual similar-text check (BOK-07, AUT-04). Author book statuses (BOK-08) |
| [ ] | `feat/s8-store` | `store` | Authors choose licence types and prices (LIC-01). One-copy licences (LIC-02). Licence statuses (LIC-06) |
| [ ] | `feat/s8-borrow` | `borrow` | Licence seats and the one-copy queue (RD-02). Publishes `borrow.queue.turn` |
| [ ] | `feat/s8-files` | `files` | The author's copy-protection choice (RD-06) |
| [ ] | `feat/s8-payments` | `payments` | Payouts to authors once bank details are checked |
| [ ] | `feat/s8-notification` | `notification` | Messages: identity checked, book approved or changes needed, your turn in the queue |
| [ ] | `feat/s8-admin` | `clients/admin` | Identity check queue and book approval queue (ADM-02) |
| [ ] | `feat/s8-web` | `clients/web` | Author sign-up, the six-step publishing flow, licence settings |

## Slice 9: Families

**Journey:** a parent adds a child, sets limits and approves requests.
**Done when:** a child sees only books for their age, asks to buy one, and the parent approves it.

| Done | Branch | Service | What gets built |
| --- | --- | --- | --- |
| [ ] | `feat/s9-users` | `users` | A parent adds a child and gives consent (FAM-01). Limits: age range, daily goal, approval before buying (FAM-03). When the account becomes the child's own, by country (FAM-06). Publishes `users.family.changed` |
| [ ] | `feat/s9-books` | `books` | Children see only books rated for their age (FAM-04) |
| [ ] | `feat/s9-reading` | `reading` | Titles, progress and time spent shown to the parent, with the child told and notes kept private (FAM-02) |
| [ ] | `feat/s9-store` | `store` | Parent approval before a child buys |
| [ ] | `feat/s9-membership` | `membership` | Family plans, where the library offers them (MEM-03) |
| [ ] | `feat/s9-borrow` | `borrow` | Family rules on loans; no fines for children |
| [ ] | `feat/s9-web` | `clients/web` | Family screens for parents and children |
| [ ] | `feat/s9-mobile` | `clients/mobile` | The same screens |

## Slice 10: Schools

**Journey:** a school registers, imports its classes, invites students and parents, assigns reading, lends soft and hard copies, reads reports, and graduates students.
**Done when:** a teacher assigns a book to a class, a primary pupil signs in with a QR card and reads it, and the teacher and the parent see the progress.
**Blocked by:** open questions 8, 12, 13, 14 and 15.

| Done | Branch | Service | What gets built |
| --- | --- | --- | --- |
| [ ] | `feat/s10-library` | `library` | Schools register like libraries and are approved (SCH-01): primary, secondary and universities (SCH-02) |
| [ ] | `feat/s10-users` | `users` | School roles: admin, school library, teacher, student, parent (SCH-03). Pupil accounts created by the school, with a parent invited to link (SCH-06) |
| [ ] | `feat/s10-auth` | `auth` | Pupil sign-in with a school code and a QR card or picture password (ACC-11) |
| [ ] | `feat/s10-classroom` | `classroom` | Levels, classes and students imported from a file (SCH-04). Enrolments by invite or by activating a membership (SCH-05). Assignments with due dates and chapters (SCH-07). Materials by subject (SCH-08), with the right to share confirmed (SCH-09). Reports for teachers, admins and parents (SCH-12 to SCH-15). Transfers (SCH-16). Graduation (SCH-17, SCH-18). School rules (SCH-19). Publishes the `classroom.*` events |
| [ ] | `feat/s10-classroom-worker` | `classroom` worker | `classroom.import.requested`: classes and students from a file |
| [ ] | `feat/s10-borrow` | `borrow` | Soft and hard copy requests (SCH-10, SCH-11). Class licence access. Listens to `classroom.enrolment.*` |
| [ ] | `feat/s10-store` | `store` | Class licences for a term or a year (LIC-03) |
| [ ] | `feat/s10-payments` | `payments` | School plans per enrolled student (SCH-20, open question 8) |
| [ ] | `feat/s10-reading` | `reading` | Progress on assigned books for class reports |
| [ ] | `feat/s10-files` | `files` | Teachers' material uploads |
| [ ] | `feat/s10-notification` | `notification` | Messages: invitations, new assignment, graduation, transfer |
| [ ] | `feat/s10-web` | `clients/web` | School admin, teacher, student and parent screens |
| [ ] | `feat/s10-mobile` | `clients/mobile` | Student and parent screens, and pupil sign-in |

## Slice 11: Support and moderation

**Journey:** tickets, reports, appeals, reviews and ratings.
**Done when:** a reader reports a review, staff hide it, the writer appeals, and a different reviewer decides.

| Done | Branch | Service | What gets built |
| --- | --- | --- | --- |
| [ ] | `feat/s11-support` | `support` | Tickets with statuses (SUP-01). Reports on any content (SUP-02). Warn, hide, suspend or ban, with one appeal to a different reviewer (SUP-03). Copyright complaints that hide a book during review (SUP-04). Approved, time-limited, logged access to a tenant's data (SUP-05). Publishes `support.report.created`, `support.content.actioned` |
| [ ] | `feat/s11-books` | `books` | Reviews and ratings, moderated (BOK-10). Hiding a book after a complaint. Publishes `books.book.hidden` |
| [ ] | `feat/s11-classroom` | `classroom` | Staff taking down teacher material (SCH-09) |
| [ ] | `feat/s11-users` | `users` | Suspension from moderation (`users.account.suspended`). Download your data (ACC-08), now that most services hold data |
| [ ] | `feat/s11-admin` | `clients/admin` | Report, appeal and ticket queues (ADM-02) |
| [ ] | `feat/s11-web` | `clients/web` | Reviews, ratings, reporting, help and tickets |

## Slice 12: Dashboards and marketing site

**Journey:** library and author dashboards, and the public website.
**Done when:** a library's dashboard matches its real loans, and public book pages appear in search engines with structured data.

| Done | Branch | Service | What gets built |
| --- | --- | --- | --- |
| [ ] | `feat/s12-analytics` | `analytics` | Built only from events (ANA-03). Library dashboard (ANA-01). Author overview with totals only, never which reader (ANA-02, AUT-06) |
| [ ] | `feat/s12-marketing` | `clients/marketing` | Home and the pages for libraries, schools and authors, about, help, contact, privacy, terms (WEB-01). Public book, author and library pages rendered on the server with structured data (WEB-02, DIS-04). SEO and AEO (WEB-04) |
| [ ] | `feat/s12-admin` | `clients/admin` | Staff and roles by team, rules by country, system health (ADM-04) |
| [ ] | `feat/s12-web` | `clients/web` | Library and author dashboards |

## Slice 13: Hardening

**Journey:** none new. Release 1 is made ready to go live.
**Done when:** the gates at the end of ROADMAP.md are ticked.

| Done | Branch | Covers |
| --- | --- | --- |
| [ ] | `chore/s13-load-tests` | Load tests against the targets in REQUIREMENTS_NON_FUNCTIONAL.md |
| [ ] | `chore/s13-security` | Security review and penetration test fixes |
| [ ] | `chore/s13-accessibility` | WCAG 2.2 AA audit fixes |
| [ ] | `chore/s13-recovery` | Disaster recovery drill: restore within the RTO |

## Services at a glance

Which slices touch each release 1 service. **Bold** is the slice where the service is first built.

| Service | Slices |
| --- | --- |
| `gateway` | **0**, 1, 2 |
| `audit` | **0**; other services publish their sensitive actions to it |
| `auth` | **1**, 2, 10 |
| `users` | **1**, 2, 9, 10, 11 |
| `email` | **1** |
| `notification` | **1**, then each slice adds its messages (2, 4, 5, 8, 10) |
| `library` | **2**, 3, 4, 7, 10 |
| `files` (and workers) | **2**, 6, 8, 10 |
| `books` (and import worker) | **3**, 6, 8, 9, 11 |
| `search` | **3**, 5 |
| `borrow` | **3**, 5, 6, 7, 8, 9, 10 |
| `membership` | **4**, 7, 9 |
| `reading` | **6**, 9, 10 |
| `notes` | **6** |
| `ledger` | **7** |
| `payments` | **7**, 8, 10 |
| `inventory` | **7** |
| `store` | **7**, 8, 9, 10 |
| `invoice` | **7** |
| `authors` | **8** |
| `classroom` | **10**, 11 |
| `support` | **11** |
| `analytics` | **12** |

## After release 1

These services stay runnable shells until their batch. Each batch gets its own slices when it is planned.

| Batch | Services |
| --- | --- |
| Batch 2: Community | `chat`, `room` |
| Batch 3: Money and growth | `awards`, `marketing` |
| Batch 4: Library and integrations | `integrations` |
| Batch 5: Rich media | `media`, `video`, `voice` |
| Batch 6: Intelligence | `recommendations`, `translations` |
