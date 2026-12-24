# Open questions

Not decided yet. The owner decides; engineering builds so these can change late. When one is answered, move it to the right doc, write an ADR if it is architectural, and delete it here.

## Business

| # | Question | Blocks |
| --- | --- | --- |
| 1 | Launch country, currency and languages | Payment provider, tax, children's age of consent, data residency, app store rules |
| 2 | Library plan prices and member limits | Plan pages, billing |
| 6 | Buying inside the mobile app, or only on the website | Mobile checkout |
| 7 | Final product name and logo | Domains, app stores, branding |
| 8 | School plan prices | School billing |
| 9 | Whether the service fee applies to licences sold to schools | Pricing |
| 10 | Paid plan for readers | Later |

## Product

| # | Question | Blocks |
| --- | --- | --- |
| 11 | Offline licence check after 30 days | Reader offline logic |
| 12 | University students must agree before parents get access | Consent flows |
| 13 | Watermark with the reader's name on protected school material | Reader rendering |
| 14 | Offline downloads per class or per school | School rules |
| 15 | What happens to a teacher's uploaded materials when they leave | `classroom` ownership |

## Engineering

| # | Question | Blocks |
| --- | --- | --- |
| 16 | Cloud provider, or self-hosted Kubernetes | Infrastructure as code, costs |
| 17 | Object storage server (SeaweedFS, Ceph RGW or a cloud provider's S3) | `files`, `media` |
| 18 | Copy protection on the web reader (Readium LCP covers apps; web needs a separate approach) | Web reader |
| 19 | Readium LCP certification cost and timing | Copy-protected books at launch |
| 20 | Production trace sampling rate | Observability costs |
| 21 | Where logs are stored (Loki proposed) | Observability |
| 22 | Remaining monitoring tools | Observability |
| 23 | `deploy/` versus `infra/` boundary (proposal in CLOUD_INFRASTRUCTURE.md) | Repo layout |
| 24 | Where Rust engines live: inside their service folder (proposed) or a shared `engines/` folder | Repo layout |
| 25 | SMS provider for phone checks and urgent notices | `notification`, `authors` |
| 26 | Identity check provider for authors | `authors` |
| 27 | Resource names that two services both list in SERVICES.md: `sessions` (auth, reading), `devices` (auth, notification), `exports` (users, notes), `imports` (books, classroom), `reports` (support, classroom). The gateway routes each to the first for now | `gateway` routes, API paths |
