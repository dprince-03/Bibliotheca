# invoice workflow

Issues numbered invoices and receipts.

**Planned.** Slice 7. Steps, paths and refusals can change when it is built.

## The whole workflow

```mermaid
flowchart LR
  paid([Payment succeeded<br/>or refunded]) --> num[Next number] --> pdf[PDF in files] --> told[Buyer is told]
```

## Contents

- [Issue a receipt](#issue-a-receipt)
- [See my invoices: invoices](#see-my-invoices-invoices)

## Issue a receipt

Started by: Kafka, not a client.

```mermaid
flowchart TD
  s0(["Start"])
  s1["Receive<br/>payments.payment.succeeded.v1<br/>or refunded.v1"]
  s0 --> s1
  s2{"Was it issued before?"}
  s1 --> s2
  r2("Nothing changes")
  s2 -->|Yes| r2
  s3["Take the next number.<br/>There are never gaps"]
  s2 -->|No| s3
  s4["Make the PDF and keep it<br/>in files"]
  s3 --> s4
  s5[/"Event: invoice.issued.v1,<br/>for notification"/]
  s4 --> s5
  s6(["The buyer is told"])
  s5 --> s6
```

## See my invoices: `invoices`

Started by: a buyer or a seller.

```mermaid
flowchart TD
  s0(["Request"])
  s1["Find the invoices this<br/>person may see"]
  s0 --> s1
  s2(["A list. The PDF opens<br/>through a 5-minute link<br/>from files"])
  s1 --> s2
```

---

[All workflows](README.md) · Service: [`services/invoice`](../../services/invoice/README.md) · Contract: [`contracts/openapi/invoice/v1.yaml`](../../contracts/openapi/invoice/v1.yaml)
