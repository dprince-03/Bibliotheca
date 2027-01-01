# ledger workflow

Keeps the permanent record of money, for staff and other services only.

**Planned.** Slice 7. Steps, paths and refusals can change when it is built.

## The whole workflow

```mermaid
flowchart LR
  ev([Events from payments<br/>and store]) --> post[Entries that add up to zero] --> book[(Ledger)]
  book --> bal[Balances]
```

## Contents

- [Record a movement: entries](#record-a-movement-entries)
- [See a balance: balances](#see-a-balance-balances)

## Record a movement: `entries`

Started by: Kafka, not a client.

```mermaid
flowchart TD
  s0(["Start"])
  s1["Receive an event from<br/>payments or store"]
  s0 --> s1
  s2{"Was it recorded before?"}
  s1 --> s2
  r2("Nothing changes")
  s2 -->|Yes| r2
  s3["Work out who is owed what"]
  s2 -->|No| s3
  s4{"Do the entries add up to<br/>zero?"}
  s3 --> s4
  r4("Nothing is saved, and staff<br/>are alerted")
  s4 -->|No| r4
  s5["Add the entries"]
  s4 -->|Yes| s5
  s6(["Recorded for good"])
  s5 --> s6
```

- Entries are never changed or deleted. A mistake is fixed with new entries.

## See a balance: `balances`

Started by: finance staff, or another service.

```mermaid
flowchart TD
  s0(["Request"])
  s1["Add up the account's<br/>entries"]
  s0 --> s1
  s2(["What the platform owes,<br/>holds or earned"])
  s1 --> s2
```

---

[All workflows](README.md) · Service: [`services/ledger`](../../services/ledger/README.md) · Contract: [`contracts/openapi/ledger/v1.yaml`](../../contracts/openapi/ledger/v1.yaml)
