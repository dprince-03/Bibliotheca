# audit workflow

Keeps a record of sensitive actions that nobody can change.

**Built.** Slice 0.

## The whole workflow

```mermaid
flowchart LR
  act[A service does<br/>something sensitive] -->|same transaction| ev([audit.action.recorded.v1])
  ev --> keep[audit keeps a record] --> read[Platform staff read it]
```

## Contents

- [Read the records: GET /v1/audit-events](#read-the-records-get-v1audit-events)
- [Keep a record](#keep-a-record)

## Read the records: `GET /v1/audit-events`

Started by: platform staff.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Does the token hold the<br/>audit.read role?"}
  s0 --> s1
  r1("403")
  s1 -->|No| r1
  s2{"Are the filters, page size<br/>and cursor valid?"}
  s1 -->|Yes| s2
  r2("400 VALIDATION_FAILED or<br/>INVALID_CURSOR")
  s2 -->|No| r2
  s3["Find the records that<br/>match every filter,<br/>newest first"]
  s2 -->|Yes| s3
  s4(["200 with a page and the<br/>next cursor"])
  s3 --> s4
```

- Filters: tenant, person, action, target and dates.
- Only the admin gateway routes this path ([gateway](gateway.md)).

## Keep a record

Started by: Kafka, not a client.

```mermaid
flowchart TD
  s0(["Start"])
  s1["Receive<br/>audit.action.recorded.v1"]
  s0 --> s1
  s2{"Does it follow the rules,<br/>with IDs and codes only?"}
  s1 --> s2
  r2("Skipped, and counted for an<br/>alert")
  s2 -->|No| r2
  s3{"Was this event kept<br/>before?"}
  s2 -->|Yes| s3
  r3("Nothing changes")
  s3 -->|Yes| r3
  s4["Add the record"]
  s3 -->|No| s4
  s5(["Done"])
  s4 --> s5
```

- Any other failure is tried again until it works, because a record must not be lost.

---

[All workflows](README.md) · Service: [`services/audit`](../../services/audit/README.md) · Contract: [`contracts/openapi/audit/v1.yaml`](../../contracts/openapi/audit/v1.yaml)
