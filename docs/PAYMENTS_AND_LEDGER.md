# Payments and ledger

How money moves, and how the code must record it. Business rules come from the design doc's Pricing and money tab. Labels: **D** decided, **P** proposed.

## Rules

| Rule | Label |
| --- | --- |
| The platform earns a service fee on every sale, paid membership and licence, added on top of the seller's price and paid by the buyer | D |
| Rates: 10% for authors and Community libraries; 6% Starter, 4% Growth, 3% Network | D (2026-12-20) |
| No platform fee on donations or fines; donors can add an optional tip | D (donations 2026-12-20; fines P) |
| The seller's share covers the payment provider's fee | D |
| One checkout becomes one order per seller | D |
| Library and author can split a seller price by agreement; each order stores a copy of the split | D (copy P) |
| Digital refunds within 7 days if less than 10% consumed; the refund returns the service fee | D (fee return P) |
| Earnings are held until the refund window ends, then paid weekly above a minimum | P |
| Large refunds need a second staff member's approval | P |
| Whoever creates a discount pays for it | P |

## Money in code

- Amounts are **integers in the currency's smallest unit** (kobo, cents) plus an ISO 4217 currency code. Never floats.
- Every price calculation lives in one library per language, with the same test vectors in every language.
- Rounding: compute the fee as `round_half_up(price × rate)` in the smallest unit; the buyer pays `price + fee`. The platform absorbs any rounding difference.
- Store the rate used on each order line, so later rate changes never change past orders.

### Test vectors

| Seller price | Rate | Fee | Buyer pays |
| --- | --- | --- | --- |
| 100000 | 10% | 10000 | 110000 |
| 200000 | 6% | 12000 | 212000 |
| 149900 | 10% | 14990 | 164890 |
| 99 | 10% | 10 | 109 |
| 0 (free) | any | 0 | 0 |

## Payment provider

Not decided; it depends on the launch country. `payments` hides the provider behind one interface (`PaymentProvider`) with: create charge, confirm, refund, create subscription, cancel subscription, create payout, verify webhook. Card details never touch our systems; the provider's hosted fields or checkout pages collect them.

## Flows

### Checkout (saga, orchestrated by `store`)

1. `store` validates the basket, splits it by seller, prices each line, and asks `inventory` to hold print stock for 15 minutes.
2. `store` creates orders in `pending` and asks `payments` to create one charge for the total, with an idempotency key.
3. The buyer pays on the provider's page.
4. The provider's webhook reaches `payments`, which verifies the signature, marks the payment `succeeded`, and publishes `payments.payment.succeeded.v1`.
5. `store` marks orders `paid`; `ledger` records the entries; `invoice` issues receipts; `borrow` grants digital access; `inventory` converts holds into sales.
6. If payment fails or the hold expires, `store` cancels the orders and `inventory` releases stock.

Every step is idempotent: replaying any event changes nothing the second time.

### Refund

1. Reader asks for a refund; `store` checks the rule (time and percentage read, from `reading`).
2. `payments` refunds through the provider; on success publishes `payments.payment.refunded.v1`.
3. `store` marks the order `refunded`; `borrow` revokes access; `ledger` reverses the entries.

### Payout

1. Each day, `payments` moves earnings past their hold date from `held` to `ready`.
2. Weekly, ready balances above the minimum become a payout to the seller's verified bank account.
3. Statuses: held, ready, sent, paid, failed. A failure alerts finance and the seller.

## Ledger (`ledger`)

Double-entry and append-only. Each transaction has entries that sum to zero per currency. Nothing is updated or deleted; mistakes are corrected with new entries.

### Accounts

| Account | Meaning |
| --- | --- |
| `cash:provider:<provider>` | Money held by the payment provider for us |
| `payable:seller:<tenant_id>` | What we owe a library, school or author |
| `revenue:service_fee` | Platform service fees |
| `revenue:plan` | Library and school plan income |
| `revenue:tip` | Optional tips |
| `expense:provider_fee` | Payment provider fees (charged to the seller's side) |
| `expense:rounding` | Rounding absorbed by the platform |

### Example: e-book 1,000 from an author, 10% fee, provider fee 20

| Account | Debit | Credit |
| --- | --- | --- |
| `cash:provider` | 1,080 | |
| `payable:seller:author` | | 980 |
| `revenue:service_fee` | | 100 |
| **Total** | **1,080** | **1,080** |

The buyer paid 1,100; the provider kept its 20 fee and holds 1,080 for us. Because the seller's share covers the provider fee, the author is owed 980 (1,000 less 20), and the platform keeps the full 100. Real postings use smallest units.

## Invoices (`invoice`)

- Sequential numbers per issuing entity and per year, with no gaps.
- PDFs stored through `files`; the record keeps the number, totals, tax and a hash of the PDF.
- Tax is configurable per country and not decided.

## Open questions

- Launch country, currency and payment provider
- Tax on the service fee and on digital goods per country
- Whether plans can be paid by bank transfer as well as card
