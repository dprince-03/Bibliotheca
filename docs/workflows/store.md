# store workflow

Sells books and licences, from basket to refund.

**Planned.** Slice 7. Steps, paths and refusals can change when it is built.

## The whole workflow

```mermaid
sequenceDiagram
  participant B as Buyer
  participant S as store
  participant I as inventory
  participant P as payments
  participant V as Payment provider
  participant L as ledger
  participant N as invoice
  participant W as borrow
  B->>S: Check out a basket, from one or more sellers
  S->>I: Hold printed stock for 15 minutes
  S->>S: One pending order per seller
  S->>P: One charge for the total
  B->>V: Pay on the provider's page
  V->>P: Signed webhook
  alt Paid
    P-)S: payments.payment.succeeded.v1
    P-)L: Record the entries
    P-)N: Issue the receipts
    S->>S: Mark the orders paid
    S-)W: store.order.completed.v1, so e-books open
    S-)I: store.order.completed.v1, so holds become sales
  else Payment failed or the hold expired
    S->>S: Cancel the orders
    S->>I: Release the stock
  end
```

## Contents

- [Fill a basket: baskets](#fill-a-basket-baskets)
- [Check out: checkouts](#check-out-checkouts)
- [See my orders: orders](#see-my-orders-orders)
- [Ask for a refund: refunds](#ask-for-a-refund-refunds)
- [Share income: splits](#share-income-splits)

## Fill a basket: `baskets`

Started by: a buyer.

```mermaid
flowchart TD
  s0(["Request"])
  s1["Add books or licences,<br/>from one seller or<br/>several"]
  s0 --> s1
  s2["Show the full price, with<br/>the service fee"]
  s1 --> s2
  s3(["Ready to check out"])
  s2 --> s3
```

- On the mobile apps, buying moves to the website for now (proposed).

## Check out: `checkouts`

Started by: a buyer.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Is everything still for<br/>sale?"}
  s0 --> s1
  r1("Refused, with what changed")
  s1 -->|No| r1
  s2{"Is the buyer a child who<br/>needs approval?"}
  s1 -->|Yes| s2
  r2("Waits for the parent")
  s2 -->|Yes| r2
  s3["Price each line and make<br/>one order per seller"]
  s2 -->|No| s3
  s4{"Did inventory hold the<br/>printed books for 15<br/>minutes?"}
  s3 --> s4
  r4("Refused, out of stock")
  s4 -->|No| r4
  s5["Ask payments for one<br/>charge for the total"]
  s4 -->|Yes| s5
  s6["The buyer pays on the<br/>provider's page"]
  s5 --> s6
  s7{"Did the provider say it<br/>was paid?"}
  s6 --> s7
  r7("Orders cancelled, and stock<br/>released")
  s7 -->|No| r7
  s8[/"Event:<br/>store.order.completed.v1,<br/>for borrow, inventory,<br/>classroom and analytics"/]
  s7 -->|Yes| s8
  s9(["E-books open now. Printed<br/>books wait at the branch<br/>for 7 days"])
  s8 --> s9
```

## See my orders: `orders`

Started by: a buyer, or a seller for their own sales.

```mermaid
flowchart TD
  s0(["Request"])
  s1["Find the orders this<br/>person may see"]
  s0 --> s1
  s2(["A list, with the status<br/>of each"])
  s1 --> s2
```

- A seller sees order details, never what the buyer reads.

## Ask for a refund: `refunds`

Started by: a buyer.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Is it a digital book,<br/>bought in the last 7 days?"}
  s0 --> s1
  r1("Refused by this rule")
  s1 -->|No| r1
  s2{"Has less than 10% been<br/>read?"}
  s1 -->|Yes| s2
  r2("Refused")
  s2 -->|No| r2
  s3["Ask payments to send the<br/>money back, with the fee"]
  s2 -->|Yes| s3
  s4[/"Event:<br/>store.order.refunded.v1,<br/>for borrow, ledger and<br/>analytics"/]
  s3 --> s4
  s5(["Refunded, and the book<br/>closes"])
  s4 --> s5
```

- `store` asks `reading` how much was read. A large refund needs a second member of staff (proposed).

## Share income: `splits`

Started by: a library and an author.

```mermaid
flowchart TD
  s0(["Request"])
  s1["Agree how to divide the<br/>seller's price"]
  s0 --> s1
  s2["Keep a copy of the split<br/>on each new order"]
  s1 --> s2
  s3(["Later changes never alter<br/>past orders"])
  s2 --> s3
```

---

[All workflows](README.md) · Service: [`services/store`](../../services/store/README.md) · Contract: [`contracts/openapi/store/v1.yaml`](../../contracts/openapi/store/v1.yaml)
