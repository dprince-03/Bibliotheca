# marketing workflow

Promotions, paid placements and discounts.

**Planned.** Release B3. Steps, paths and refusals can change when it is built.

## Contents

- [Promote a book](#promote-a-book)
- [Offer a discount code](#offer-a-discount-code)

## Promote a book

Started by: a seller.

```mermaid
flowchart TD
  s0(["Request"])
  s1["Create and pay for a<br/>promotion"]
  s0 --> s1
  s2(["It shows, labelled<br/>#quot;Sponsored#quot;"])
  s1 --> s2
```

## Offer a discount code

Started by: a seller.

```mermaid
flowchart TD
  s0(["Request"])
  s1["Create a code"]
  s0 --> s1
  s2["A buyer uses it at<br/>checkout"]
  s1 --> s2
  s3(["Whoever created the code<br/>pays for the discount"])
  s2 --> s3
```

---

[All workflows](README.md) · Service: [`services/marketing`](../../services/marketing/README.md) · Contract: [`contracts/openapi/marketing/v1.yaml`](../../contracts/openapi/marketing/v1.yaml)
