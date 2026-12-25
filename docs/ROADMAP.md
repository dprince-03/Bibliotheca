# Roadmap

The product ships in batches (decided). Release 1 holds the basics, including schools. There is no launch date.

## Batches

| Batch | Contents | New services |
| --- | --- | --- |
| **Release 1: Core** | Accounts, two-step sign-in, account switcher, staff admin, libraries and membership, print lending, digital reading, notes, offline, search, reviews and ratings, shelves, low-data mode, alerts when available, authors publishing, store and payments, donations, one-copy and class licences, schools, families, notifications, accessibility, basic dashboards, marketing website | `gateway`, `auth`, `users`, `library`, `membership`, `books`, `authors`, `borrow`, `files`, `reading`, `notes`, `search`, `store`, `inventory`, `payments`, `invoice`, `ledger`, `notification`, `email`, `support`, `audit`, `classroom`, `analytics` (basic) |
| **Batch 2: Community** | Book clubs, chapter discussions, messages, shared library inbox | `chat`, `room` |
| **Batch 3: Money and growth** | Pay-per-read and whole-library licences, sponsored memberships, gifting, pre-orders, discount codes, promotions, badges and challenges, flashcards | `awards`, `marketing` |
| **Batch 4: Library and integrations** | Room booking, stocktake, kiosk, impact reports, public API and webhooks | `integrations` |
| **Batch 5: Rich media** | Audiobooks, video books, teachers' video and audio, calls, live events, captions | `media`, `video`, `voice` |
| **Batch 6: Intelligence** | Recommendations, translation, text recognition for rare works, automatic similar-text check, server read-aloud | `recommendations`, `translations` |
| **Later** | Referrals, delivery of printed books | – |

## Release 1 build order (proposed)

Build in vertical slices: each slice is a journey someone can use end to end, tested before the next starts. The order is decided (2026-12-25); what each slice builds in each service, one branch per service per slice, is in [BUILD_PLAN.md](BUILD_PLAN.md).

| Slice | Journey | Services and clients |
| --- | --- | --- |
| 0. Platform foundation | A request reaches a service and back with a trace | Kubernetes, CI/CD, `gateway`, OpenTelemetry, `contracts/` tooling, `audit` |
| 1. Accounts | Sign up, verify email, sign in, two-step sign-in, switcher | `auth`, `users`, `email`, `notification`; web and mobile shells |
| 2. Libraries | A library registers, is approved, sets branches, staff and loan rules | `library`, `files`, staff admin |
| 3. Catalogue and search | Library adds and imports books; anyone searches | `books`, `search`, import worker |
| 4. Joining | A reader finds a library and joins a free plan | `membership` |
| 5. Print lending | Reserve, collect at the desk, renew, return | `borrow`, desk screens |
| 6. Digital reading | Open a library's own e-book, read, take notes, go offline, sync | `reading`, `notes`, `files` workers, reader |
| 7. Money | Paid memberships, buying books, donations, refunds, payouts | `store`, `inventory`, `payments`, `invoice`, `ledger` |
| 8. Authors | Identity check, publish, review, sell, license | `authors`, licence flows |
| 9. Families | Parent adds a child, limits, approvals | `users` (families) |
| 10. Schools | Register, import classes, invite, assign reading, soft and hard copies, reports, graduation | `classroom` |
| 11. Support and moderation | Tickets, reports, appeals, reviews and ratings | `support` |
| 12. Dashboards and marketing site | Library and author dashboards; public pages | `analytics`, `clients/marketing` |
| 13. Hardening | Load tests, security review, accessibility audit, disaster recovery drill | all |

## Gates before release 1 goes live

- [ ] Launch country, currency and payment provider chosen
- [ ] Legal review of children's data, terms and privacy for that country
- [ ] Readium LCP production certificate obtained, or copy protection deferred
- [ ] Penetration test with no open critical or high findings
- [ ] Accessibility audit passed (WCAG 2.2 AA)
- [ ] Disaster recovery restore tested within the RTO
- [ ] At least one pilot library, one school and five authors onboarded
