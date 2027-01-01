# membership workflow

Joins readers to libraries, and gives them a card.

**Planned.** Slice 4, paid plans in slice 7. Steps, paths and refusals can change when it is built.

## The whole workflow

```mermaid
flowchart TD
  near[Find libraries nearby<br/>library] --> plan[Choose a plan<br/>membership]
  plan --> free{Free?}
  free -->|Yes| active[Membership active]
  free -->|No| pending[Membership pending] --> pay[Checkout<br/>store and payments]
  pay -->|payments.payment.succeeded.v1| active
  active --> ev[membership.started.v1]
  ev --> welcome[Welcome message<br/>notification]
  active --> card[Card with a scannable code]
  active --> cancel[Cancel any time<br/>access lasts to the end of the period]
```

## Contents

- [Offer a plan: membership-plans](#offer-a-plan-membership-plans)
- [Join a library: memberships](#join-a-library-memberships)
- [Show my card: cards](#show-my-card-cards)
- [Cancel](#cancel)
- [When money or a library's plan changes](#when-money-or-a-librarys-plan-changes)

## Offer a plan: `membership-plans`

Started by: a library owner or manager.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Does this person manage<br/>this library?"}
  s0 --> s1
  r1("Refused")
  s1 -->|No| r1
  s2["Set the name, price,<br/>period, and whether<br/>families can share it"]
  s1 -->|Yes| s2
  s3(["Readers can choose it"])
  s2 --> s3
```

## Join a library: `memberships`

Started by: a signed-in reader.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Is the library taking new<br/>members?"}
  s0 --> s1
  r1("Refused, or asked to wait")
  s1 -->|No| r1
  s2{"Is the plan paid?"}
  s1 -->|Yes| s2
  r2("Pending until the reader<br/>pays. Then the same steps<br/>follow")
  s2 -->|Yes| r2
  s3["Make the membership<br/>active"]
  s2 -->|No| s3
  s4[/"Event:<br/>membership.started.v1,<br/>for borrow, analytics and<br/>notification"/]
  s3 --> s4
  s5(["A welcome message and a<br/>card"])
  s4 --> s5
```

- One membership covers every branch. A reader can join several libraries.

## Show my card: `cards`

Started by: a member.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Is the membership active?"}
  s0 --> s1
  r1("No card")
  s1 -->|No| r1
  s2["Make a signed code. It is<br/>not the membership ID"]
  s1 -->|Yes| s2
  s3(["A card the desk can scan"])
  s2 --> s3
```

## Cancel

Started by: a member.

```mermaid
flowchart TD
  s0(["Request"])
  s1["Cancel at any time"]
  s0 --> s1
  s2{"Within 48 hours, with<br/>nothing borrowed or read?"}
  s1 --> s2
  r2("Full refund, and it ends now")
  s2 -->|Yes| r2
  s3["Keep access until the end<br/>of the paid period"]
  s2 -->|No| s3
  s4[/"Event:<br/>membership.ended.v1"/]
  s3 --> s4
  s5(["Ended"])
  s4 --> s5
```

## When money or a library's plan changes

Started by: Kafka, not a client.

```mermaid
flowchart TD
  s0(["Start"])
  s1["Which event is it?"]
  s0 --> s1
  s2["payments.payment.succeeded.v1:<br/>make the pending<br/>membership active"]
  s1 --> s2
  s3["library.plan.lapsed.v1:<br/>stop new members"]
  s1 --> s3
  s4(["Done"])
  s2 --> s4
  s3 --> s4
```

- When the number of active members changes, `membership.active-count.changed.v1` tells `library`.

---

[All workflows](README.md) · Service: [`services/membership`](../../services/membership/README.md) · Contract: [`contracts/openapi/membership/v1.yaml`](../../contracts/openapi/membership/v1.yaml)
