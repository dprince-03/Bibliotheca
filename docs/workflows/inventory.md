# inventory workflow

Counts printed books for sale at each branch.

**Planned.** Slice 7. Steps, paths and refusals can change when it is built.

## The whole workflow

```mermaid
flowchart LR
  stock[In stock] -->|checkout starts| held[Held for 15 minutes]
  held -->|paid| sold[Sold]
  held -->|not paid in time| stock
```

## Contents

- [Set stock: stock](#set-stock-stock)
- [Hold stock: holds](#hold-stock-holds)
- [Turn a hold into a sale](#turn-a-hold-into-a-sale)
- [Let a hold go](#let-a-hold-go)

## Set stock: `stock`

Started by: a library's staff.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Does this person work in<br/>this library?"}
  s0 --> s1
  r1("Refused")
  s1 -->|No| r1
  s2["Set how many are for sale<br/>at the branch"]
  s1 -->|Yes| s2
  s3(["Shown in the store"])
  s2 --> s3
```

## Hold stock: `holds`

Started by: store, at checkout.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Are there enough left?"}
  s0 --> s1
  r1("Refused, out of stock")
  s1 -->|No| r1
  s2["Take them out of stock<br/>for 15 minutes"]
  s1 -->|Yes| s2
  s3(["Held"])
  s2 --> s3
```

## Turn a hold into a sale

Started by: Kafka, not a client.

```mermaid
flowchart TD
  s0(["Start"])
  s1["Receive<br/>store.order.completed.v1"]
  s0 --> s1
  s2["Mark the held books as<br/>sold"]
  s1 --> s2
  s3(["Done"])
  s2 --> s3
```

## Let a hold go

Started by: a scheduled job, not a client.

```mermaid
flowchart TD
  s0(["Start"])
  s1["15 minutes pass with no<br/>payment"]
  s0 --> s1
  s2["Put the books back in<br/>stock"]
  s1 --> s2
  s3[/"Event:<br/>inventory.hold.expired.v1,<br/>for store"/]
  s2 --> s3
  s4(["store cancels the order"])
  s3 --> s4
```

- This event is named in [SERVICES.md](../SERVICES.md) but is not in the contracts yet.

---

[All workflows](README.md) · Service: [`services/inventory`](../../services/inventory/README.md) · Contract: [`contracts/openapi/inventory/v1.yaml`](../../contracts/openapi/inventory/v1.yaml)
