# payments workflow

Takes money, gives it back, and pays sellers.

**Planned.** Slice 7. Steps, paths and refusals can change when it is built.

## The whole workflow

```mermaid
flowchart LR
  buyer[Buyer] --> provider[Payment provider] -->|signed webhook| pay[payments]
  pay --> ok([Payment succeeded,<br/>failed or refunded]) --> others[store, membership,<br/>library, ledger, invoice]
  pay -->|weekly| seller[Seller's bank]
```

## Contents

- [Take a payment: charges](#take-a-payment-charges)
- [Hear from the provider: webhooks](#hear-from-the-provider-webhooks)
- [Pay for a plan: subscriptions](#pay-for-a-plan-subscriptions)
- [Send money back](#send-money-back)
- [Pay a seller: payouts](#pay-a-seller-payouts)

## Take a payment: `charges`

Started by: store.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Was this same request sent<br/>before?"}
  s0 --> s1
  r1("The first charge is used, so<br/>nobody pays twice")
  s1 -->|Yes| r1
  s2["Make one charge for the<br/>total with the provider"]
  s1 -->|No| s2
  s3(["A link to the provider's<br/>page"])
  s2 --> s3
```

- Card details never touch our systems.

## Hear from the provider: `webhooks`

Started by: the payment provider.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Is the signature genuine?"}
  s0 --> s1
  r1("Refused")
  s1 -->|No| r1
  s2{"Was this message handled<br/>before?"}
  s1 -->|Yes| s2
  r2("Nothing changes")
  s2 -->|Yes| r2
  s3["Mark the payment as<br/>succeeded or failed"]
  s2 -->|No| s3
  s4[/"Event:<br/>payments.payment.succeeded.v1<br/>or failed.v1"/]
  s3 --> s4
  s5(["Accepted"])
  s4 --> s5
```

- This decides what is paid, never the buyer's browser.

## Pay for a plan: `subscriptions`

Started by: a library, or a member with a paid plan.

```mermaid
flowchart TD
  s0(["Request"])
  s1["Start a subscription with<br/>the provider"]
  s0 --> s1
  s2["The provider charges it<br/>every period"]
  s1 --> s2
  s3[/"Event:<br/>payments.subscription<br/>events, for library"/]
  s2 --> s3
  s4{"Did a charge fail?"}
  s3 --> s4
  r4("The plan or membership is<br/>marked overdue")
  s4 -->|Yes| r4
  s5(["The plan goes on"])
  s4 -->|No| s5
```

## Send money back

Started by: store, for an allowed refund.

```mermaid
flowchart TD
  s0(["Request"])
  s1["Ask the provider to<br/>refund"]
  s0 --> s1
  s2{"Did it work?"}
  s1 --> s2
  r2("Finance is told")
  s2 -->|No| r2
  s3[/"Event:<br/>payments.payment.refunded.v1,<br/>for store, ledger and<br/>invoice"/]
  s2 -->|Yes| s3
  s4(["The buyer has the money<br/>back"])
  s3 --> s4
```

## Pay a seller: `payouts`

Started by: a weekly job, not a client.

```mermaid
flowchart TD
  s0(["Start"])
  s1["Each day, earnings past<br/>the refund window become<br/>ready"]
  s0 --> s1
  s2["Each week, find sellers<br/>above the minimum"]
  s1 --> s2
  s3{"Is the bank account<br/>checked?"}
  s2 --> s3
  r3("Held until it is")
  s3 -->|No| r3
  s4["Send the payout through<br/>the provider"]
  s3 -->|Yes| s4
  s5{"Did it fail?"}
  s4 --> s5
  r5("payments.payout.failed.v1.<br/>Finance and the seller are<br/>told")
  s5 -->|Yes| r5
  s6[/"Event:<br/>payments.payout.sent.v1,<br/>for notification and<br/>ledger"/]
  s5 -->|No| s6
  s7(["Paid"])
  s6 --> s7
```

---

[All workflows](README.md) · Service: [`services/payments`](../../services/payments/README.md) · Contract: [`contracts/openapi/payments/v1.yaml`](../../contracts/openapi/payments/v1.yaml)
