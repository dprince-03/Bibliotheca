# 0019. Pricing: fee by plan, no fee on donations, licence types

- Status: Accepted (owner's decision, 2026-12-20)
- Date: 2026-12-20

## Context

The first rules charged a flat 10% on every sale, membership and donation, and let library members open authors' e-books without limit. That charged libraries twice for the same member (a subscription by member count plus a fee on each membership), made donors pay 10% extra, and left no way to pay authors for library reads.

## Decision

- The service fee is added on top and paid by the buyer, at a rate set by the seller: 10% for authors and Community libraries, 6% Starter, 4% Growth, 3% Network.
- Donations carry no platform fee; donors can add an optional tip, never pre-selected.
- Authors' e-books open under licences the author offers: one copy, pay per read, whole library, and class licences for schools. A library's own digital books open with no waiting.

## Consequences

- `store` prices each line with the seller's rate and saves the rate on the order line.
- `borrow` enforces licence seats, queues and class access; one-copy and class licences ship in release 1, pay per read and whole library in batch 3.
- Plan prices and member limits are still not decided.

## Alternatives considered

- Flat 10% on everything: simpler, but double-charges growing libraries.
- Unlimited access by default: no payment model for authors.
