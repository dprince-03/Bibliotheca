# System design

How the main flows work across services, with the decisions that keep them correct under load and failure. Read [ARCHITECTURE.md](ARCHITECTURE.md) first.

## 1. Sign-in and account switching

```mermaid
sequenceDiagram
  participant C as Client
  participant G as gateway
  participant A as auth
  C->>G: POST /v1/sessions (email, password)
  G->>A: forward
  A-->>C: a challenge (if two-step sign-in is on)
  C->>A: POST /v1/sessions/two-step (challenge, code)
  A-->>C: access token (10 min) + refresh token (rotating)
  C->>A: PUT /v1/sessions/current/tenant (tenant)
  A-->>C: new access token scoped to that tenant
```

- The access token carries the account ID and, for staff and school roles, one active `tenant_id` and role. Reader tokens carry no tenant.
- `auth` keeps its own copy of roles, from `users.role.granted.v1` and `users.role.revoked.v1`. Acting for a tenant needs a session that passed two-step sign-in.
- Switching account type issues a new token; there is no "super token" with every role.
- Pupil sign-in: the school code plus a signed QR card token or picture password creates a session bound to that device, with a short refresh lifetime. A lost card is revoked by the school.

## 2. Joining a library

1. Client calls `search` or `library` (`GET /v1/libraries?near=lat,lng`), which uses PostGIS.
2. Free plan: `membership` creates an active membership and publishes `membership.started.v1`.
3. Paid plan: `membership` creates a pending membership and calls `store` to start checkout; on `payments.payment.succeeded.v1` it becomes active.
4. `notification` sends the welcome; the card's code is a signed token, not the membership ID.

## 3. Reserving and lending a printed copy

```mermaid
sequenceDiagram
  participant R as Reader app
  participant B as borrow
  participant M as membership
  participant N as notification
  participant D as Desk
  R->>B: POST /v1/reservations (book, branch)
  B->>M: is member active? (cached 60 s)
  B-->>R: reservation waiting (position)
  Note over B: copy returned → assign to first waiting
  B->>N: borrow.hold.ready.v1
  D->>B: POST /v1/loans (card token, copy barcode)
  B->>B: single active loan per copy (unique partial index)
  B-->>D: loan started, due date
```

- A partial unique index on `loans(copy_id) WHERE returned_at IS NULL` guarantees one active loan per copy, even with two desks scanning at once.
- Desk requests carry an idempotency key, so a double scan never creates two loans.
- Renewal is refused if any reservation waits for the book.
- Offline desk: lending is paused (decided). The desk shows the paused state; it does not queue loans locally in R1.

## 4. Opening a digital book

1. Client asks `borrow` for access: `POST /v1/access` with the book format.
2. `borrow` checks the rule in order: owned by the reader → library's own digital book with active membership → class licence for the student's class → licence seat (one copy: free seat or queue) → free read.
3. If allowed, `borrow` records the access and asks `files` for a short-lived link (5 minutes). For copy-protected books on apps, `files` returns a Readium LCP licence bound to the reader and device (up to 5 devices).
4. The client downloads, opens, and reports progress to `reading`.
5. Offline: the client keeps the licence and must check in within 30 days.

Web reader: Readium LCP targets reading apps. The web reader streams resources through short-lived signed URLs, renders in a canvas or sandboxed frame, disables printing and adds a name watermark for protected school material. This is a deterrent, not full protection (open question 18).

## 5. Checkout

The `store` orchestrates a saga; see [PAYMENTS_AND_LEDGER.md](PAYMENTS_AND_LEDGER.md). Key points:

- Stock holds expire after 15 minutes, by a scheduled job in `inventory`.
- Idempotency keys on every payment and order call.
- The webhook from the payment provider is the source of truth for "paid", not the client's redirect.

## 6. Publishing a book

1. Author uploads files to `files` (pre-signed upload URL). A job scans for viruses, checks type and size, and reads EPUB or PDF metadata (Rust worker).
2. Author completes details in `books`; submits; status becomes `in_review`.
3. Staff review in the admin app. In R1 the similar-text check is manual; in B6 a Rust worker runs it on submission.
4. On approval `books` publishes `books.book.published.v1`; `search` indexes it, `store` lists it, `borrow` enables licences.

## 7. Schools

```mermaid
sequenceDiagram
  participant SA as School admin
  participant C as classroom
  participant U as users
  participant N as notification
  participant T as Teacher
  participant S as Student
  SA->>C: import classes and students (file)
  C->>C: job validates rows, reports errors
  C->>U: find accounts by email or phone
  C->>N: invite or "activate your membership?"
  S->>C: accept → enrolment active
  T->>C: POST /v1/classes/{id}/assignments
  C->>N: classroom.assignment.created.v1
  S->>C: GET /v1/me/school (reading due, materials)
```

- `classroom` owns levels, classes, enrolments, assignments, materials, rules and school reports.
- The school library reuses `library` (as a tenant of type `school`), `borrow` and `books`.
- Class licences are bought through `store`; `borrow` grants access to enrolled students while the enrolment and licence are active.
- Graduation: `classroom` sets enrolments to `graduated`, publishes `classroom.student.graduated.v1`; `borrow` revokes class access; the attendance record stays.
- Transfer: the sending school starts it, the receiving school accepts, and `classroom` moves the profile; history stays with the person.
- Parent views read assignment status from `classroom`, filtered by the school's parent access rule.

## 8. Notifications

1. Services publish domain events (never "send email" commands across services).
2. `notification` decides who, which channel and when, respecting preferences and quiet hours.
3. It queues jobs: `email.send.v1` for `email`, push jobs for FCM and APNs. Urgent and bulk use separate queues.

## 9. Search indexing

- `search` listens to `books.*`, `borrow.copy.*` and `library.*` events, and queues indexing jobs for its Rust worker.
- Availability is updated by events within seconds; it is a hint, and `borrow` is checked again before reserving.

## 10. Reading sync

- Clients send progress at most every 30 seconds and on close; `reading` keeps the furthest position per device and resolves by the latest timestamp, prompting "Continue from page 112?" when devices disagree.
- `reading` publishes a daily summary per reader (`reading.daily.completed.v1`) for `analytics`, and `awards` in B3.

## Consistency and failure

| Concern | Approach |
| --- | --- |
| Publishing events reliably | Transactional outbox per service; a relay publishes and keeps the `traceparent` |
| Consuming twice | Every consumer records processed event IDs (idempotent) |
| A service is down | Circuit breaker; the caller degrades (for example, show "availability unknown") |
| Long workflows | Sagas with explicit compensations (checkout, transfer) |
| Jobs failing | Retries with growing delays, then a dead-letter queue that alerts staff |
| Clock-dependent rules (due dates, holds) | Server time in UTC; scheduled jobs are idempotent |

## Capacity sketch (release 1 assumptions)

- 10,000 concurrent readers sending progress every 30 seconds ≈ 330 writes per second to `reading` (MongoDB handles this on a small replica set).
- 5 million catalogue records at about 2 KB each ≈ 10 GB in `books`; the search index is of similar size.
- E-books average 2 MB; 100,000 titles ≈ 200 GB of object storage, before covers and backups.
