# Events and jobs

Kafka carries **events** (facts that happened, many listeners). RabbitMQ carries **jobs** (one unit of work, one worker). Both are versioned (decided) and defined in Protobuf in `contracts/proto/` (proposed).

## Naming (proposed)

- Events: `service.thing.happened.v1`, such as `borrow.loan.started.v1`. One Kafka topic per event name. The thing may be left out when it is the service's own record: `invoice.issued.v1`, `membership.started.v1` (proposed 2026-12-28).
- Jobs: `service.work.requested.v1`, such as `files.scan.requested.v1`. One RabbitMQ queue per job name, plus `.retry` and `.dlq` queues.
- The first part is the service whose package declares the message, and the version is the package's: `bibliotheca.borrow.v1` declares `borrow.….v1` (proposed 2026-12-28).
- Lower case; words may hold hyphens (`availability-changed`).
- Protobuf packages carry the version: `bibliotheca.borrow.v1`.
- **Checked in CI** (`make -C contracts names`): every name in `contracts/` follows these rules and is declared once, this page's tables list the same names as the contracts, and service code quotes no name that no contract declares.

## Rules (proposed)

1. **IDs, not personal data.** Events carry IDs and the minimum facts. Listeners fetch details by API if they need them.
2. **Envelope on every message:** `event_id` (UUIDv7), `occurred_at`, `producer`, `tenant_id` (if any), `traceparent`.
3. **Outbox:** written in the same transaction as the change; a relay publishes and marks it sent.
4. **Idempotent consumers:** record `event_id` in `processed_events`; skip repeats.
5. **Ordering:** Kafka key = the aggregate ID (`loan_id`, `order_id`), so one aggregate's events stay in order.
6. **Breaking changes:** publish `.v2` alongside `.v1` until every listener moves; never reuse a field number; removed fields become `reserved`.
7. **CI:** `buf lint`, `buf breaking` against `main`, and the name check on every change to `contracts/`.
8. **Retention:** Kafka keeps events 7 days (longer for topics analytics replays: 30 days).

## Envelope

```proto
syntax = "proto3";
package bibliotheca.common.v1;

message Envelope {
  string event_id = 1;      // UUIDv7
  string occurred_at = 2;   // RFC 3339 UTC
  string producer = 3;      // service name
  optional string tenant_id = 4;
  string traceparent = 5;   // W3C trace context
}
```

## Release 1 events

| Event | Producer | Payload (IDs and facts) | Main listeners |
| --- | --- | --- | --- |
| `auth.account.registered.v1` | auth | account_id | users, notification |
| `auth.session.started.v1` | auth | account_id, session_id | notification (the "new sign-in" message) |
| `email.delivery.failed.v1` | email | delivery_id, account_id, template, reason_code | none yet |
| `users.account.suspended.v1` | users | account_id | auth, every service holding personal data |
| `users.account.deleted.v1` | users | account_id | every service holding personal data |
| `users.family.changed.v1` | users | family_id, account_ids | borrow, classroom, notification |
| `users.role.granted.v1` / `revoked.v1` | users | account_id, tenant_id, role, grant_id | auth |
| `library.application.decided.v1` | library | tenant_id, decision, tenant_type, owner_account_id | notification, search, users |
| `library.tenant.changed.v1` | library | tenant_id | search |
| `library.staff-invitation.accepted.v1` | library | tenant_id, invitation_id, account_id, role | users |
| `library.plan.changed.v1` / `lapsed.v1` | library | tenant_id, plan, status | borrow, store, membership, notification |
| `membership.started.v1` / `ended.v1` | membership | membership_id, tenant_id, account_id | borrow, analytics, notification |
| `membership.active-count.changed.v1` | membership | tenant_id, count | library |
| `books.book.published.v1` / `withdrawn.v1` / `hidden.v1` | books | book_id, tenant_id, version | search, store, borrow |
| `audit.action.recorded.v1` | any service | action, actor (type, account_id), target (type, id), reason_code | audit |

### Audit events (decided 2026-12-26)

- A service records a sensitive action by publishing `audit.action.recorded.v1` through its outbox, in the same transaction as the action. `audit` listens to this one topic only, not to other services' events.
- The event carries IDs and codes only. `action` is a code such as `library.application.rejected`; `reason_code` is a code such as `DOCUMENTS_UNREADABLE`. A free-text reason stays in the service that owns it (decided 2026-12-26).
- The tenant, time, producer and trace come from the envelope.
- `audit` skips an event that breaks a rule, logs where it was and which rule, and counts it in `audit_events_rejected_total` for an alert (proposed). Any other failure is retried until it succeeds, 1 second then doubling to 1 minute, because a record must not be lost (proposed).
| `authors.identity.verified.v1` / `failed.v1` | authors | author_id | books, notification |
| `borrow.loan.started.v1` | borrow | loan_id, tenant_id, account_id, copy_id, due_at | notification, analytics |
| `borrow.book.returned.v1` | borrow | loan_id, copy_id | search, analytics |
| `borrow.hold.ready.v1` | borrow | reservation_id, collect_by | notification |
| `borrow.queue.turn.v1` | borrow | licence_id, account_id | notification |
| `borrow.copy.availability-changed.v1` | borrow | book_id, tenant_id, branch_id, available | search |
| `reading.daily.completed.v1` | reading | account_id, day, minutes | analytics, classroom, awards (B3) |
| `reading.book.finished.v1` | reading | account_id, book_format_id | classroom, analytics |
| `store.order.completed.v1` | store | order_id, seller_tenant_id, lines | borrow, inventory, analytics, classroom |
| `store.order.refunded.v1` | store | order_id | borrow, ledger, analytics |
| `payments.payment.succeeded.v1` / `failed.v1` / `refunded.v1` | payments | payment_id, checkout_id, amount | store, membership, library, ledger, invoice |
| `payments.payout.sent.v1` / `failed.v1` | payments | payout_id, tenant_id | notification, ledger |
| `invoice.issued.v1` | invoice | invoice_id, file_id | notification |
| `classroom.enrolment.activated.v1` / `ended.v1` | classroom | enrolment_id, tenant_id, account_id, class_id | borrow, notification |
| `classroom.assignment.created.v1` | classroom | assignment_id, class_id, due_at | notification |
| `classroom.student.graduated.v1` / `transferred.v1` | classroom | account_id, tenant_id | borrow, notification, analytics |
| `support.report.created.v1` | support | report_id, content_ref | notification |
| `support.content.actioned.v1` | support | content_ref, action | books, classroom, chat (B2) |
| `files.file.ready.v1` / `blocked.v1` | files | file_id, owner_service; blocked adds reason_code | owner service |

## Release 1 jobs

| Job | Producer | Worker | Notes |
| --- | --- | --- | --- |
| `files.scan.requested.v1` | files | Rust files worker | Virus scan, type and size checks |
| `files.scan-record.requested.v1` | Rust files worker | files | Record what a scan found. The worker has no database access (proposed 2027-01-01) |
| `files.epub.inspect.requested.v1` | files | Rust files worker | Read EPUB or PDF metadata |
| `files.lcp.protect.requested.v1` | files | Rust files worker | Encrypt with LCP |
| `books.import.requested.v1` | books | Rust import worker | CSV and MARC imports, row report |
| `classroom.import.requested.v1` | classroom | classroom worker | Classes and students |
| `search.index.requested.v1` | search | Rust search worker | Batch indexing |
| `email.send.requested.v1` | notification | email | Separate urgent and bulk queues: the name plus `.urgent` or `.bulk`. Holds the address and sometimes a secret link (ADR 0022): never logged, nor kept after sending |
| `notification.push.requested.v1` | notification | notification worker | FCM and APNs |
| `inventory.hold.expire.requested.v1` | scheduler | inventory | Release stock after 15 minutes |
| `payments.payout.run.requested.v1` | scheduler | payments | Weekly payouts |
| `users.erasure.requested.v1` | users | each service's erasure worker | After the 30-day wait |

## Failure handling

- Retries with growing delays: 30 s, 2 min, 10 min, 1 h, 6 h.
- Then the dead-letter queue, which alerts the owning team with the job ID and error.
- Workers are idempotent: a repeat job does nothing new.
- In RabbitMQ (proposed 2027-01-01, built first in `email`): each wait has its own queue, such as `<queue>.retry.30s`, because RabbitMQ only lets go of the job at the front of a queue. A waiting job goes back to the main queue by itself when its time is up. Dead jobs go to `<queue>.dlq`.
- A failure that trying again cannot fix skips the waits: a job that cannot be read goes straight to the dead-letter queue.
