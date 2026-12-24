# Bibliotheca developer docs

Everything the development team needs: what to build, how the system fits together, and how to build, test and run it. Pick a document from the list.

55

documents for the repo, the same files as the zip

Search documents

Show all documents

## Start

- [Bibliotheca](#doc-readme)  
  README.md
- [Bibliotheca documentation](#doc-readme)  
  docs/README.md
- [CLAUDE.md](#doc-claude)  
  CLAUDE.md
- [Contributing](#doc-contributing)  
  CONTRIBUTING.md
- [Security policy](#doc-security)  
  SECURITY.md
- [Changelog](#doc-changelog)  
  CHANGELOG.md

## Product

- [Functional requirements](#doc-requirements-functional)  
  docs/REQUIREMENTS_FUNCTIONAL.md
- [Non-functional requirements](#doc-requirements-non-functional)  
  docs/REQUIREMENTS_NON_FUNCTIONAL.md
- [Payments and ledger](#doc-payments-and-ledger)  
  docs/PAYMENTS_AND_LEDGER.md
- [Roadmap](#doc-roadmap)  
  docs/ROADMAP.md
- [Open questions](#doc-open-questions)  
  docs/OPEN_QUESTIONS.md
- [Glossary](#doc-glossary)  
  docs/GLOSSARY.md

## Architecture

- [Architecture](#doc-architecture)  
  docs/ARCHITECTURE.md
- [System design](#doc-system-design)  
  docs/SYSTEM_DESIGN.md
- [Services](#doc-services)  
  docs/SERVICES.md
- [Systems: build or use](#doc-systems)  
  docs/SYSTEMS.md
- [Data model](#doc-data-model)  
  docs/DATA_MODEL.md
- [API](#doc-api)  
  docs/API.md
- [Events and jobs](#doc-events-and-jobs)  
  docs/EVENTS_AND_JOBS.md
- [Security and privacy](#doc-security-and-privacy)  
  docs/SECURITY_AND_PRIVACY.md

## Clients

- [Clients](#doc-clients)  
  docs/CLIENTS.md
- [Design system (for developers)](#doc-design-system)  
  docs/DESIGN_SYSTEM.md
- [SEO and AEO](#doc-seo-aeo)  
  docs/SEO_AEO.md

## Build and run

- [Project structure](#doc-project-structure)  
  docs/PROJECT_STRUCTURE.md
- [Coding standards](#doc-coding-standards)  
  docs/CODING_STANDARDS.md
- [Testing strategy](#doc-testing)  
  docs/TESTING.md
- [Git workflow](#doc-git-workflow)  
  docs/GIT_WORKFLOW.md
- [Cloud infrastructure](#doc-cloud-infrastructure)  
  docs/CLOUD_INFRASTRUCTURE.md
- [Deployment](#doc-deployment)  
  docs/DEPLOYMENT.md
- [Observability](#doc-observability)  
  docs/OBSERVABILITY.md
- [Runbooks](#doc-runbooks-readme)  
  docs/runbooks/README.md
- [Incident response](#doc-runbooks-incident-response)  
  docs/runbooks/incident-response.md
- [Dead-letter queue](#doc-runbooks-dead-letter-queue)  
  docs/runbooks/dead-letter-queue.md
- [Payments stuck as pending](#doc-runbooks-payment-webhooks)  
  docs/runbooks/payment-webhooks.md

## Decisions

- [Architecture decision records](#doc-adr-readme)  
  docs/adr/README.md
- [0001. Record architecture decisions](#doc-adr-0001-record-architecture-decisions)  
  docs/adr/0001-record-architecture-decisions.md
- [0002. Microservices with a database per service](#doc-adr-0002-microservices-database-per-service)  
  docs/adr/0002-microservices-database-per-service.md
- [0003. Java and Spring Boot as the default for services](#doc-adr-0003-java-spring-boot-services)  
  docs/adr/0003-java-spring-boot-services.md
- [0004. JavaScript, not TypeScript, in web clients](#doc-adr-0004-javascript-no-typescript)  
  docs/adr/0004-javascript-no-typescript.md
- [0005. Kafka for events, RabbitMQ for jobs](#doc-adr-0005-kafka-events-rabbitmq-jobs)  
  docs/adr/0005-kafka-events-rabbitmq-jobs.md
- [0006. PostgreSQL by default, MongoDB for a few services](#doc-adr-0006-postgresql-default-mongodb-limited)  
  docs/adr/0006-postgresql-default-mongodb-limited.md
- [0007. Tenants are organisations, with row-level security](#doc-adr-0007-tenants-are-organisations)  
  docs/adr/0007-tenants-are-organisations.md
- [0008. One app per platform, with four account types](#doc-adr-0008-one-app-per-platform)  
  docs/adr/0008-one-app-per-platform.md
- [0009. Schools built on library tenancy plus a \`classroom\` service](#doc-adr-0009-schools-on-library-tenancy)  
  docs/adr/0009-schools-on-library-tenancy.md
- [0010. Versioned contracts: OpenAPI and Protobuf](#doc-adr-0010-versioned-contracts)  
  docs/adr/0010-versioned-contracts.md
- [0011. OpenTelemetry from the first version](#doc-adr-0011-opentelemetry-from-day-one)  
  docs/adr/0011-opentelemetry-from-day-one.md
- [0012. Readium LCP for copy protection](#doc-adr-0012-readium-lcp-copy-protection)  
  docs/adr/0012-readium-lcp-copy-protection.md
- [0013. Tauri desktop app reusing the web app](#doc-adr-0013-tauri-desktop-reuses-web)  
  docs/adr/0013-tauri-desktop-reuses-web.md
- [0014. Compose Multiplatform for Android and iOS](#doc-adr-0014-compose-multiplatform-mobile)  
  docs/adr/0014-compose-multiplatform-mobile.md
- [0015. Object storage without MinIO](#doc-adr-0015-object-storage-not-minio)  
  docs/adr/0015-object-storage-not-minio.md
- [0016. Envoy as the gateway](#doc-adr-0016-envoy-gateway)  
  docs/adr/0016-envoy-gateway.md
- [0017. A separate internal staff admin app](#doc-adr-0017-separate-staff-admin)  
  docs/adr/0017-separate-staff-admin.md
- [0018. Ship in batches, release 1 first](#doc-adr-0018-release-in-batches)  
  docs/adr/0018-release-in-batches.md
- [0019. Pricing: fee by plan, no fee on donations, licence types](#doc-adr-0019-pricing-model)  
  docs/adr/0019-pricing-model.md

## History

- [Plan](#doc-plan)  
  docs/plan.md

README.md

# Bibliotheca

Bibliotheca brings the library closer to people. It connects **readers, authors, libraries and schools** in one platform, and opens up books people can't easily reach because of distance, rarity, cost or disability.

"Bibliotheca" is a working name.

## Status

Planning. No application code has been written yet. Design is with an outside designer; engineering docs are in [`docs/`](#doc-readme).

## What it is

| Account type | What it is | Main features |
| --- | --- | --- |
| Reader | A person | Find, borrow, buy and read books; notes; families; book clubs |
| Author | An organisation of one or more authors | Publish, sell, license to libraries and schools, meet readers |
| Library | An organisation with branches | Catalogue, desk lending, memberships, e-book licences, earnings |
| School | An organisation with classes | Classes, assigned reading, class materials, class licences, reports |

One person has one account and can hold several roles, such as reader, teacher and parent.

## Apps

| App | Folder | Built with |
| --- | --- | --- |
| Marketing website | `clients/marketing` | Next.js (JavaScript) |
| Bibliotheca web app | `clients/web` | Next.js (JavaScript) |
| Bibliotheca desktop app | `clients/desktop` | Rust, Tauri (wraps the web app) |
| Bibliotheca mobile app | `clients/mobile` | Kotlin, Compose Multiplatform (Android, iOS) |
| Staff admin | `clients/admin` | Next.js (JavaScript), internal only |

## Backend

33 microservices in `services/`, each with its own database. Java and Spring Boot by default, Rust for heavy workers, Python for machine learning. Services talk over versioned REST, Kafka events and RabbitMQ jobs, defined in `contracts/`. See [Architecture](#doc-architecture).

## Repository layout

```
clients/     marketing, web, desktop, mobile, admin
services/    one folder per service
contracts/   OpenAPI specs, Protobuf events and jobs
deploy/      Kubernetes manifests and Helm charts
infra/       infrastructure as code
scripts/     developer and operations scripts (Go)
docs/        all project documentation
.claude/     instructions and settings for Claude
```

See [Project structure](#doc-project-structure) for the full map.

## Where to start

| You are | Read |
| --- | --- |
| New to the project | [docs/README.md](#doc-readme), then [Functional requirements](#doc-requirements-functional) |
| Building a service | [Architecture](#doc-architecture), [Services](#doc-services), [Data model](#doc-data-model), [API](#doc-api) |
| Building a client | [Clients](#doc-clients), [Design system](#doc-design-system) |
| Running it | [Cloud infrastructure](#doc-cloud-infrastructure), [Deployment](#doc-deployment), [Runbooks](#doc-runbooks-readme) |
| An AI agent | [CLAUDE.md](#doc-claude) |

## Contributing and security

- How to contribute: [CONTRIBUTING.md](#doc-contributing)
- How to report a vulnerability: [SECURITY.md](#doc-security)
- What changed: [CHANGELOG.md](#doc-changelog)

docs/README.md

# Bibliotheca documentation

Everything the development team needs. Start with the product, then the area you are working on. Rules are labelled **decided**, **proposed** or **not decided**; when a doc and the owner disagree, the owner wins and the doc is updated.

The **design** (every screen, the design system, visual direction) is in the shared design doc: [Bibliotheca design brief](https://claude.ai/artifact/4YS1FPsjEBFspaZLo88Q8y).

## Product

| Doc | Covers |
| --- | --- |
| [REQUIREMENTS_FUNCTIONAL.md](#doc-requirements-functional) | Every feature, by area and release, with IDs |
| [REQUIREMENTS_NON_FUNCTIONAL.md](#doc-requirements-non-functional) | Performance, availability, security, privacy, accessibility, retention targets |
| [PAYMENTS_AND_LEDGER.md](#doc-payments-and-ledger) | Pricing rules in code, checkout, refunds, payouts, ledger |
| [ROADMAP.md](#doc-roadmap) | Release batches and the release 1 build order |
| [OPEN_QUESTIONS.md](#doc-open-questions) | What is not decided yet |
| [GLOSSARY.md](#doc-glossary) | Words and their meaning in code |

## Architecture

| Doc | Covers |
| --- | --- |
| [ARCHITECTURE.md](#doc-architecture) | The system map: context, containers, tenancy, data stores, communication |
| [SYSTEM_DESIGN.md](#doc-system-design) | How the main flows work across services |
| [SERVICES.md](#doc-services) | Every service: what it owns, its store, language, release, APIs and events |
| [SYSTEMS.md](#doc-systems) | What we build and what we use (open source and third parties) |
| [DATA_MODEL.md](#doc-data-model) | Data conventions and main tables per service |
| [API.md](#doc-api) | REST rules: versions, errors, pagination, idempotency, auth |
| [EVENTS_AND_JOBS.md](#doc-events-and-jobs) | Kafka events and RabbitMQ jobs |
| [SECURITY_AND_PRIVACY.md](#doc-security-and-privacy) | Sign-in, access, children, copy protection, threat model |
| [adr/](#doc-adr-readme) | Decision records |

## Clients and design

| Doc | Covers |
| --- | --- |
| [CLIENTS.md](#doc-clients) | Marketing site, web, desktop, mobile and staff admin |
| [DESIGN_SYSTEM.md](#doc-design-system) | Tokens, themes, components and accessibility in code |
| [SEO_AEO.md](#doc-seo-aeo) | Being found by search and answer engines |

## Building and running

| Doc | Covers |
| --- | --- |
| [PROJECT_STRUCTURE.md](#doc-project-structure) | The repo map |
| [CODING_STANDARDS.md](#doc-coding-standards) | Rules per language |
| [TESTING.md](#doc-testing) | Test layers and must-have tests |
| [GIT_WORKFLOW.md](#doc-git-workflow) | Branches, commits, pull requests |
| [CLOUD_INFRASTRUCTURE.md](#doc-cloud-infrastructure) | Environments, Kubernetes, data services, backups |
| [DEPLOYMENT.md](#doc-deployment) | CI/CD, releases, migrations, rollback |
| [OBSERVABILITY.md](#doc-observability) | Traces, metrics, logs, objectives, alerts |
| [runbooks/](#doc-runbooks-readme) | Operating guides |

## History

`plan.md` is the planning log, with decisions in the order they were made. These docs are the current state; where they differ, these docs win.

CLAUDE.md

# CLAUDE.md

Instructions for Claude and other AI coding agents working in this repository. Keep this file short; details live in `docs/`.

## The project

Bibliotheca connects readers, authors, libraries and schools. It is a microservice platform with one web app, one desktop app, one mobile app, a separate marketing website and a separate internal staff admin. Read `docs/README.md` first.

## Current phase

**Planning.** No application code yet.

- Do not create or edit files under `services/`, `clients/`, `contracts/`, `deploy/` or `infra/` unless the owner asks for it in this session. `.claude/settings.json` blocks this during planning.
- Do not stage, commit, push or run destructive Git commands. The owner commits.
- Record every decision in `docs/` and add a line to `CHANGELOG.md`.

## Non-negotiable rules

1. **No TypeScript anywhere.** Next.js apps use JavaScript. Use JSDoc comments for types where they help.
2. **Each service owns its database.** Never read or write another service's database. Talk through `contracts/` only.
3. **Every API is versioned**: REST paths (`/v1/...`), Kafka events (`service.thing.happened.v1`), RabbitMQ jobs.
4. **Tenants are organisations only** (authors, libraries, schools). Readers are users. Every tenant-owned row carries `tenant_id` and is protected by PostgreSQL row-level security.
5. **Money** is stored as whole numbers in the currency's smallest unit, with a currency code. Never floating point.
6. **IDs** are UUIDv7. Timestamps are UTC.
7. **No personal data** in logs, traces, span attributes, baggage, Kafka events or error reports. Events carry IDs.
8. **Secrets never go in Git.** Use `.env.example` with dummy values.
9. **Children's data** follows the rules in `docs/SECURITY_AND_PRIVACY.md`. When unsure, ask.
10. **Accessibility** is required: WCAG 2.2 AA on every screen.

## Languages

| Where | Language |
| --- | --- |
| Services (default) | Java 21+, Spring Boot |
| Heavy workers (media, search, files, import, similar-text) | Rust |
| Recommendations, translations, server read-aloud | Python |
| Web, marketing, admin | JavaScript, Next.js |
| Mobile | Kotlin, Compose Multiplatform |
| Desktop | Rust, Tauri |
| `scripts/` | Go |

## Where things are

| Need | Look in |
| --- | --- |
| What to build | `docs/REQUIREMENTS_FUNCTIONAL.md`, `docs/ROADMAP.md` |
| Quality targets | `docs/REQUIREMENTS_NON_FUNCTIONAL.md` |
| Which service owns what | `docs/SERVICES.md` |
| Tables and conventions | `docs/DATA_MODEL.md` |
| REST rules | `docs/API.md` |
| Events and jobs | `docs/EVENTS_AND_JOBS.md` |
| Security and privacy | `docs/SECURITY_AND_PRIVACY.md` |
| Code style | `docs/CODING_STANDARDS.md` |
| Tests | `docs/TESTING.md` |
| Why a decision was made | `docs/adr/` |
| Words and their meaning | `docs/GLOSSARY.md` |
| Design for the designer | the shared design doc linked in `docs/README.md` |

## Commands

None yet. When code exists, each service and client will expose the same `make` targets: `make dev`, `make test`, `make lint`, `make build`. Update this section when they exist.

## Working style

- Plain, short sentences in docs. Sentence case headings.
- Mark every rule as **decided**, **proposed** or **not decided**.
- Ask before guessing. If a doc and the owner disagree, the owner wins; update the doc.
- Challenge weak decisions with reasons, as a senior engineer would.

CONTRIBUTING.md

# Contributing

Thank you for helping build Bibliotheca. This guide covers how work moves from an idea to `main`.

## Before you start

1. Read [docs/README.md](#doc-readme) and the doc for the area you are changing.
2. Check [docs/OPEN_QUESTIONS.md](#doc-open-questions). If your change depends on an open question, raise it first.
3. A change that alters a decision needs a new ADR in `docs/adr/`.

## Branches and commits

Follow [docs/GIT_WORKFLOW.md](#doc-git-workflow). In short:

- Branch from `main`: `feat/borrow-renewals`, `fix/store-rounding`, `docs/api-errors`.
- Commit messages use Conventional Commits: `feat(borrow): allow renewals when no reservation exists`.
- One logical change per pull request.

## Pull requests

Every pull request:

- \[ \] Describes what changed and why, and links the issue
- \[ \] Touches one service or client, unless it is a contract change
- \[ \] Updates `contracts/` first if an API, event or job changes, and passes `buf lint` and `buf breaking`
- \[ \] Adds or updates tests ([docs/TESTING.md](#doc-testing))
- \[ \] Adds a migration for any schema change, safe to run with the old code still live
- \[ \] Updates docs and `CHANGELOG.md`
- \[ \] Has no secrets, no personal data in logs, no TypeScript
- \[ \] Passes CI

At least one reviewer approves. Changes to `auth`, `payments`, `ledger`, `audit`, `classroom` or children's data need a second reviewer.

## Code style

See [docs/CODING_STANDARDS.md](#doc-coding-standards). Formatters and linters run in CI; run them locally first.

## Reporting bugs

Open an issue with: what you did, what you expected, what happened, and the trace ID if there is one. Never paste personal data or tokens.

## Security issues

Do not open a public issue. Follow [SECURITY.md](#doc-security).

SECURITY.md

# Security policy

## Reporting a vulnerability

Email **security@\[domain to be chosen\]** with:

- What you found and where
- Steps to reproduce
- The impact you think it has

Do not open a public issue, and do not access, change or delete other people's data while testing.

We will:

| Step | Target |
| --- | --- |
| Acknowledge your report | 2 working days |
| Give a first assessment | 5 working days |
| Fix critical issues | 7 days |
| Fix high issues | 30 days |
| Tell you when it is fixed | On release |

A `/.well-known/security.txt` file will point here on every public domain.

## Scope

In scope: the marketing website, the Bibliotheca web, desktop and mobile apps, the public API, and every service behind them.

Out of scope: denial-of-service testing, social engineering, physical attacks, and third-party services we use (report those to the vendor).

## Supported versions

Only the latest release of each app and the current versions of each API are supported. Deprecated API versions get security fixes until their sunset date.

## How we build securely

See [docs/SECURITY_AND_PRIVACY.md](#doc-security-and-privacy) for authentication, authorisation, encryption, children's data, copy protection and the threat model.

CHANGELOG.md

# Changelog

## 2026-12-20

- Decided: the service fee drops as a library's plan grows (10%, 6%, 4%, 3%); donations carry no platform fee, with an optional tip; authors' e-books open under licence types (one copy, pay per read, whole library, class) instead of unlimited access. Recorded in ADR 0019.
- The launch country is still not decided.

## 2026-12-14

- Replaced the 11 audience apps with five: a marketing website, one Bibliotheca app on web, desktop and mobile, and a separate internal staff admin.
- Recorded four account types (reader, author, library, school); tenants are organisations only.
- Added schools as an account type for primary schools, secondary schools and universities, shipping in release 1, with classes, assigned reading, class materials, class licences, reports, transfers and graduation.
- Recorded the release plan: release 1 core, then community, money and growth, library and integrations, rich media, and intelligence batches.
- Proposed a pricing model: free Community plan for libraries, service fee by plan, no fee on donations, three e-book licence types plus class licences.
- Proposed the `classroom` and `integrations` services.
- Replaced `docs/design-brief/` with the shared design doc, including a 264-screen inventory that the designer delivers in full.
- Added the developer documentation set in `docs/` and root files (`README.md`, `CLAUDE.md`, `CONTRIBUTING.md`, `SECURITY.md`).
- Recorded that MinIO is not used for object storage, because its community edition is no longer maintained.

## 2026-12-11

- Added `.claude/CLAUDE.md`, a short project guide for Claude, and `.claude/settings.json`, which blocks edits to the code folders during planning, blocks staging, committing and destructive Git commands, and hides `.env` files.
- Recorded that every API is versioned, and proposed version rules and Protobuf with `buf` checks for events and jobs, in `docs/plan.md`.
- Recorded no TypeScript (Next.js apps use JavaScript) and Go for `scripts/` in `docs/plan.md`.
- Recorded that services and tooling can use different languages, and proposed which heavy workloads become Rust engines, in `docs/plan.md`.
- Recorded that `translations` uses machine learning to translate documents, written in Python, in `docs/plan.md`.
- Added `docs/design-brief/`: a design brief for an outside designer (product, rules, apps and screens, journeys and statuses, design requirements), plus a single PDF, `bibliotheca-design-brief.pdf`. The owner stopped work on the HTML mock-ups; a designer will do the design from this brief.
- Recorded author approval, identity checks, public pages and free reads in `docs/plan.md`.
- Finished the Group B questions and added Group C proposals in `docs/plan.md`.
- Recorded fines, badges and progress visibility, and proposed unlimited digital books by default, in `docs/plan.md`.
- Agreed unlimited digital books by default and added Group D proposals in `docs/plan.md`.
- Finished the Group D questions and added Group E proposals in `docs/plan.md`.
- Recorded the 10% added commission, revenue splits and refunds, and added Group F proposals, in `docs/plan.md`.
- Finished the Group E and F questions and added data proposals in `docs/plan.md`.
- Recorded the account deletion rule and the proposed book tables in `docs/plan.md`.
- Agreed PostgreSQL for `books` and added communication proposals in `docs/plan.md`.
- Agreed RabbitMQ and added security and privacy proposals in `docs/plan.md`.
- Agreed MFA, copy protection and the `audit` service, added `services/audit`, and added client proposals in `docs/plan.md`.
- Added the new `membership`, `search` and `translations` folders to the service list in `docs/plan.md`.
- Recorded the 11 client apps, separated by audience, in `docs/plan.md`.
- Added `shared` folders under `clients/web`, `clients/mobile` and `clients/desktop`.
- Added `docs/mockups.html`, a temporary mock-up of every screen, and `docs/system-map.html`, diagrams of the systems, their communication and their states.
- Project owner rejected the first mock-up. It was made without the skills in `.claude/skills/`; the redesign must use them.
- Redesigned both pages with glass panels and a modern software-product style. They now live in `docs/mock-ups/`.

## 2026-12-10

- Added `docs/plan.md` and recorded the chosen technology stack.
- Recorded the microservices, database-per-service, job queue and S3 storage decisions in `docs/plan.md`, with a proposed service map.
- Recorded OpenAPI as the API documentation standard in `docs/plan.md`.
- Recorded OpenTelemetry, the Collector, Tempo and the trace propagation rules in `docs/plan.md`.
- Recorded the project structure and its open questions in `docs/plan.md`.
- Renamed the service folders to lowercase and recorded the updated service list in `docs/plan.md`: `borrow` replaces lending; `books`, `authors` and `gateway` are new.
- Recorded the multi-tenant and author account decisions in `docs/plan.md`.
- Recorded separate library catalogues, library and author selling, and the expanded service list in `docs/plan.md`.
- Recorded what `files`, `media`, `room`, `video`, `voice`, `notes` and `awards` do in `docs/plan.md`.
- Updated the service list in `docs/plan.md` to match the folders: added `audio`, `library` and `voice`, renamed `analysis` to `analytics`, and removed `author_auth`.
- Recorded that `video` and `voice` stay separate in `docs/plan.md`.
- Moved `services/audio` into `services/media/audio`, and added `services/media/video` and `services/reading`.
- Recorded the planning-first decision and a proposed agenda in `docs/plan.md`.
- Recorded the purpose, user and revenue answers in `docs/plan.md`.
- Recorded the main goal, both office types and both subscription types in `docs/plan.md`.
- Recorded the reader, library and author triangle, the priority access barriers, cross-library search and the membership share in `docs/plan.md`.
- Recorded how libraries register and readers join, with the Group A proposals, in `docs/plan.md`.
- Recorded membership-based pricing, branch coverage and family accounts in `docs/plan.md`.
- Finished the Group A questions and added Group B proposals in `docs/plan.md`.

docs/REQUIREMENTS_FUNCTIONAL.md

# Functional requirements

What the product must do, by area. Each requirement has an ID, the release it ships in, and a label: **D** decided by the owner, **P** proposed (likely, not final). Screens for each area are listed in the design doc's Screen inventory.

Releases: **R1** core · **B2** community · **B3** money and growth · **B4** library and integrations · **B5** rich media · **B6** intelligence. See [ROADMAP.md](#doc-roadmap).

## 1. Accounts and identity (`auth`, `users`)

| ID | Requirement | Rel | Label |
| --- | --- | --- | --- |
| ACC-01 | A person signs up with email and password, and verifies the email before using paid or social features | R1 | D |
| ACC-02 | One account per person works in every app and every account type | R1 | D |
| ACC-03 | Two-step sign-in is required for librarians, library owners, authors, school admins, teachers and staff; optional for readers | R1 | D (P for school admins, teachers) |
| ACC-04 | Two-step sign-in uses an authenticator app (TOTP) with one-time backup codes; passkeys later | R1 | P |
| ACC-05 | Forgot and reset password by an emailed link that expires after 30 minutes and works once | R1 | P |
| ACC-06 | A person sees and signs out their devices and sessions | R1 | P |
| ACC-07 | Deleting an account waits 30 days and can be cancelled; then personal data is erased and financial records kept as the law requires | R1 | D |
| ACC-08 | A person can download their data | R1 | P |
| ACC-09 | Invitations (library staff, school staff, students, parents) arrive by email and are accepted after sign-in or sign-up | R1 | D |
| ACC-10 | An account switcher moves between the person's roles: reader, author, library staff, school roles | R1 | D |
| ACC-11 | Primary pupils sign in with a school code and a QR card or picture password; no email needed | R1 | D |
| ACC-12 | Accounts have statuses: invited, active, suspended, being deleted, deleted | R1 | D |

**Acceptance:** a person who is a reader, a teacher and a parent signs in once and reaches all three roles from the switcher; a librarian without two-step sign-in set up cannot reach the library account; a deleted account cannot sign in, and its email can be reused after 30 days.

## 2. Libraries (`library`)

| ID | Requirement | Rel | Label |
| --- | --- | --- | --- |
| LIB-01 | A library registers itself: name, branches, location, government registration documents | R1 | D |
| LIB-02 | Staff approve, reject (with a reason) or ask for more information | R1 | D |
| LIB-03 | Approval and the library's plan are separate statuses; a plan is chosen after approval | R1 | P |
| LIB-04 | Plans by active members: Community (free, up to 300), Starter, Growth, Network | R1 | P |
| LIB-05 | Over the member limit: 60 days to move up, then new members wait; existing members are never locked out | R1 | P |
| LIB-06 | A lapsed plan gets a 14-day grace period, then the library is restricted: no new loans, sales or members | R1 | P |
| LIB-07 | Owners manage branches, staff, roles (owner, manager, librarian) and loan rules | R1 | D |
| LIB-08 | Each library sets loan rules; defaults are 14-day loans, 5 books, 2 renewals, 3 days to collect | R1 | D (defaults P) |
| LIB-09 | Custom staff roles on Growth and Network plans | R1 | P |

## 3. Membership (`membership`)

| ID | Requirement | Rel | Label |
| --- | --- | --- | --- |
| MEM-01 | A reader finds libraries near them on a list or map and joins one or several | R1 | D |
| MEM-02 | Libraries define free and paid plans (monthly, yearly, student); one membership covers every branch | R1 | D |
| MEM-03 | Each library chooses whether to offer a family plan | R1 | D |
| MEM-04 | A member gets a membership card with a scannable code | R1 | D |
| MEM-05 | Statuses: pending, active, payment overdue, suspended, ended | R1 | D |
| MEM-06 | Cancel any time; access lasts to the end of the period; full refund within 48 hours if nothing was borrowed or read | R1 | P |
| MEM-07 | Sponsored memberships: a sponsor pays for a group of readers | B3 | P |

## 4. Books and catalogue (`books`, `inventory`)

| ID | Requirement | Rel | Label |
| --- | --- | --- | --- |
| BOK-01 | Each library and each author has its own catalogue; libraries do not share catalogues | R1 | D |
| BOK-02 | A book has one or more formats (print, e-book, audiobook, video book); ISBN belongs to a format | R1 | D |
| BOK-03 | Every book carries a rights record, age rating and accessibility details | R1 | P |
| BOK-04 | Librarians add books by ISBN look-up, by hand, or by importing thousands from CSV or MARC | R1 | P |
| BOK-05 | A book has copies per branch; each copy has a barcode and a status | R1 | D |
| BOK-06 | A library uploads its own digital books (rare, local, public domain) | R1 | P |
| BOK-07 | Every author book is approved by staff before it goes on sale | R1 | D |
| BOK-08 | Statuses: draft, in review, changes needed, published, hidden after a complaint, withdrawn | R1 | D |
| BOK-09 | Withdrawing stops new loans and sales; existing loans and purchases continue | R1 | P |
| BOK-10 | Reviews and ratings by readers, moderated | R1 | D |
| BOK-11 | Stock for sale is tracked per branch, and held for 15 minutes at checkout | R1 | P |

## 5. Search and discovery (`search`)

| ID | Requirement | Rel | Label |
| --- | --- | --- | --- |
| DIS-01 | Anyone, signed in or not, searches every library's public listings at once | R1 | D |
| DIS-02 | Results group by ISBN and show which libraries have the book and its availability per format | R1 | P |
| DIS-03 | Filters: format, subject, language, age rating, availability, free, nearby | R1 | P |
| DIS-04 | Public book, author and library pages are indexable by search engines | R1 | D |
| DIS-05 | Shelves: want to read, reading, finished | R1 | D |
| DIS-06 | Alert me when a wanted book becomes available at a nearby or member library | R1 | D |
| DIS-07 | Recommendations from the reader's own libraries, with a reason; paid placements labelled | B6 | P |

## 6. Print lending (`borrow`)

| ID | Requirement | Rel | Label |
| --- | --- | --- | --- |
| LEN-01 | A member reserves a copy at a chosen branch; reservations are first come, first served | R1 | D (order P) |
| LEN-02 | A ready reservation is collected within the library's window (default 3 days) using a code | R1 | D |
| LEN-03 | At the desk, a librarian scans the card or code, then the book, to lend; scans the book to return | R1 | D |
| LEN-04 | A copy has only one active loan, guaranteed by the database | R1 | P |
| LEN-05 | Renewals are allowed up to the limit unless someone is waiting | R1 | P |
| LEN-06 | Reminders before the due date, on the due date and when overdue | R1 | D |
| LEN-07 | Fines, if the library charges them, are capped at the replacement price and never charged to children | R1 | D (cap P) |
| LEN-08 | The desk works with a USB scanner on desktop and the camera on phones | R1 | D |
| LEN-09 | When the desk is offline, lending is paused and the screen says so | R1 | D |
| LEN-10 | Undo the last desk action within 2 minutes | R1 | P |

## 7. Digital reading (`reading`, `files`, `borrow`)

| ID | Requirement | Rel | Label |
| --- | --- | --- | --- |
| RD-01 | Members open a library's own digital books with no waiting | R1 | D |
| RD-02 | Authors' books open under the library's or school's licence; one-copy licences use a queue | R1 | D |
| RD-03 | The reader: light, dark, sepia; text size and spacing; dyslexia-friendly font; read-aloud; table of contents; search in book | R1 | D |
| RD-04 | Reading position syncs across devices ("Continue from page 112?") | R1 | P |
| RD-05 | Books download for offline reading and work offline for 30 days before a licence check | R1 | P |
| RD-06 | Authors choose copy protection; protected books open on up to 5 devices per reader | R1 | D |
| RD-07 | No app can print a book | R1 | D |
| RD-08 | Screenshots are blocked where the device allows; protected school material carries a light name watermark | R1 | P |
| RD-09 | Free reads: three opted-in books in one 21-day period per free account | R1 | D |
| RD-10 | Low-data mode: text only, covers off, downloads on Wi-Fi only | R1 | D |
| RD-11 | Dictionary look-up inside the reader | R1 | P |
| RD-12 | Read-aloud uses the device's own text-to-speech in R1; server voices later | R1 | P |
| RD-13 | Audiobook and video book players | B5 | D |

## 8. Notes (`notes`)

| ID | Requirement | Rel | Label |
| --- | --- | --- | --- |
| NOT-01 | Highlights, notes and bookmarks, linked to their place in the book | R1 | D |
| NOT-02 | Notes are private by default and kept after a loan or licence ends | R1 | P |
| NOT-03 | Notes beside the book on tablets and open folding phones | R1 | D |
| NOT-04 | Export notes with citations (APA, MLA) | R1 | P |
| NOT-05 | Notes work offline and sync when online | R1 | P |
| NOT-06 | Flashcards from highlights | B3 | P |

## 9. Licences (`store`, `borrow`)

| ID | Requirement | Rel | Label |
| --- | --- | --- | --- |
| LIC-01 | Authors choose which licence types to offer and set prices | R1 | D |
| LIC-02 | One-copy licence: one reader at a time, permanent or 12 or 24 months | R1 | D |
| LIC-03 | Class licence: every student in one class for one term or year | R1 | D |
| LIC-04 | Pay-per-read licence with a monthly cap set by the library | B3 | D |
| LIC-05 | Whole-library licence: unlimited readers for 12 months | B3 | D |
| LIC-06 | Licence statuses: active, ending soon, monthly limit reached, ended | R1 | P |

## 10. Store, checkout and payments (`store`, `payments`, `invoice`, `ledger`)

Money rules in detail: [PAYMENTS_AND_LEDGER.md](#doc-payments-and-ledger).

| ID | Requirement | Rel | Label |
| --- | --- | --- | --- |
| STO-01 | Prices shown are the full amount the buyer pays, including the service fee, from the first time a price appears | R1 | D |
| STO-02 | A basket holds items from several sellers; one payment creates one order per seller | R1 | D |
| STO-03 | E-books open straight after payment; printed books are collected from a branch within 7 days | R1 | D (7 days P) |
| STO-04 | Digital refunds within 7 days if less than 10% read or played | R1 | D |
| STO-05 | Donations to libraries and authors, with no platform fee and an optional tip | R1 | D |
| STO-06 | Invoices and receipts with sequential numbers | R1 | P |
| STO-07 | Seller payouts held until the refund window ends, then weekly | R1 | P |
| STO-08 | Library and author income split by agreement; each order keeps a copy of the split | R1 | D |
| STO-09 | Purchases on mobile hand off to the website until in-app purchase is decided | R1 | P |
| STO-10 | Gifting, pre-orders, discount codes | B3 | P |

## 11. Authors (`authors`, `books`)

| ID | Requirement | Rel | Label |
| --- | --- | --- | --- |
| AUT-01 | Anyone can join as an author after an identity check | R1 | D |
| AUT-02 | Checks in stages: email, phone and two-step sign-in to join; ID and selfie before the first book; bank and tax details before the first payout | R1 | P |
| AUT-03 | Publish a book in six steps; save and leave at any step | R1 | D |
| AUT-04 | Every book is reviewed by staff; the similar-text check is manual in R1 and automatic in B6 | R1 | D |
| AUT-05 | Pen names; only staff see the legal name | R1 | P |
| AUT-06 | Authors see totals only, never which reader bought or read a book | R1 | D |
| AUT-07 | Claim an existing author profile | R1 | P |
| AUT-08 | Promotions, advance copies, pre-orders, discount codes | B3 | P |

## 12. Schools (`classroom`, `library`, `borrow`, `store`)

| ID | Requirement | Rel | Label |
| --- | --- | --- | --- |
| SCH-01 | Schools register like libraries, with documents, and are approved by staff | R1 | D |
| SCH-02 | Schools cover primary, secondary and universities | R1 | D |
| SCH-03 | Roles: school admin, school library, teacher, student, parent | R1 | D |
| SCH-04 | The school imports levels, classes and students from a file | R1 | P |
| SCH-05 | Students with email join by invite or by activating a membership the school offers; nobody joins without accepting | R1 | D |
| SCH-06 | Primary pupils' accounts are created by the school; a parent is invited to link | R1 | D |
| SCH-07 | Teachers assign books to a class or student with a due date and optional chapters | R1 | D |
| SCH-08 | Teachers add class materials by subject: documents, e-books, links (video and audio in B5) | R1 | D |
| SCH-09 | Teachers confirm the right to share each upload; staff can take material down | R1 | P |
| SCH-10 | Students request a school library book as a soft copy or a hard copy | R1 | D |
| SCH-11 | Soft copies need digital rights, a class licence, or a public-domain or open licence | R1 | P |
| SCH-12 | Reports: class progress (teacher), school usage (admin), my child (parent) | R1 | D |
| SCH-13 | Teachers see progress only on books they assigned | R1 | P |
| SCH-14 | Parents see assigned books and curriculum; progress for primary and secondary | R1 | D |
| SCH-15 | University parent access is off by default, the school can turn it on, and the student must agree | R1 | D (agreement P) |
| SCH-16 | A school transfers a student's profile to another school on request | R1 | D |
| SCH-17 | Graduated or departed students lose student privileges; the school keeps an attendance record | R1 | D |
| SCH-18 | The account and personal notes stay with the person; for a child, with the parent | R1 | D |
| SCH-19 | School rules: loan rules, age ratings per level, offline downloads, parent access | R1 | D |
| SCH-20 | School plans priced per enrolled student per term or year | R1 | P |

## 13. Families and children (`users`)

| ID | Requirement | Rel | Label |
| --- | --- | --- | --- |
| FAM-01 | A parent adds a child and gives consent | R1 | D |
| FAM-02 | Parents see titles, progress and time spent; the child is told; notes stay private | R1 | D (telling P) |
| FAM-03 | Limits: age range, daily goal, approval before buying or joining a club | R1 | D |
| FAM-04 | Children see only books rated for their age | R1 | P |
| FAM-05 | Children can't message or call adults outside their family | B2 | P |
| FAM-06 | The age a child's account becomes their own follows their country's law | R1 | D |

## 14. Notifications (`notification`, `email`)

| ID | Requirement | Rel | Label |
| --- | --- | --- | --- |
| NTF-01 | In-app, push and email channels; the full list is in the design doc's Notifications tab | R1 | D |
| NTF-02 | People set preferences and quiet hours; required messages can't be turned off | R1 | P |
| NTF-03 | Urgent and bulk messages use separate queues | R1 | P |
| NTF-04 | Every notification opens the screen where the person can act | R1 | P |

## 15. Support and moderation (`support`)

| ID | Requirement | Rel | Label |
| --- | --- | --- | --- |
| SUP-01 | Support tickets with statuses: open, assigned, waiting for you, resolved | R1 | D |
| SUP-02 | Anyone can report a book, review, message, post, profile or teacher material | R1 | P |
| SUP-03 | Staff review, then warn, hide, suspend or ban; one appeal to a different reviewer | R1 | P |
| SUP-04 | Copyright complaints can hide a book while reviewed | R1 | P |
| SUP-05 | Support access to a library's or school's data is approved, time-limited and logged | R1 | P |

## 16. Staff admin (`clients/admin`, many services)

| ID | Requirement | Rel | Label |
| --- | --- | --- | --- |
| ADM-01 | A separate internal app on its own domain | R1 | D |
| ADM-02 | Queues: library and school applications, author identity checks, book approvals, reports, appeals, tickets | R1 | D |
| ADM-03 | Finance: revenue, payouts, refunds (large ones need a second person), ledger | R1 | D |
| ADM-04 | System: staff and roles by team, rules by country, audit log, system health | R1 | D |
| ADM-05 | Every sensitive action is recorded in `audit` | R1 | D |

## 17. Dashboards and analytics (`analytics`)

| ID | Requirement | Rel | Label |
| --- | --- | --- | --- |
| ANA-01 | Library dashboard: loans, returns, overdue, reservations, members against plan, earnings | R1 | D |
| ANA-02 | Author overview: earnings held, ready, paid; sales and licences; free reads to purchases | R1 | D |
| ANA-03 | Analytics only listens to events; it never reads other services' databases | R1 | P |
| ANA-04 | Impact reports for grants and sponsors | B4 | D |

## 18. Community (`chat`, `room`) — B2

| ID | Requirement | Rel | Label |
| --- | --- | --- | --- |
| COM-01 | Readers, libraries, authors and schools create book clubs, including private ones | B2 | D |
| COM-02 | Discussion by chapter; later chapters hidden from people who haven't read that far | B2 | P |
| COM-03 | Private messages between readers; a first message from a stranger is a request | B2 | D (request P) |
| COM-04 | A shared inbox per library; authors choose who can message them | B2 | P |

## 19. Money and growth — B3

Badges for daily reading (no money value), reading goals and challenges with one rest day a week, gifting, pre-orders, discount codes paid for by whoever creates them, sponsored memberships, promotions labelled "Sponsored", pay-per-read and whole-library licences.

## 20. Library operations and integrations — B4

Room and computer booking, stocktake by scanning shelves, self-checkout kiosk, impact reports, public API keys, signed webhooks with retries and a delivery log (`integrations`), on Growth and Network plans.

## 21. Rich media — B5

Audiobooks, video books, teachers' video and audio uploads, streaming through `media`, video and voice calls and live events through a media server, recording only with everyone's consent, captions on all of them.

## 22. Intelligence — B6

Recommendations, machine translation with the rights holder's permission, text recognition for scanned rare works, automatic similar-text check on book submission, server-side read-aloud voices.

## 23. Marketing website (`clients/marketing`)

| ID | Requirement | Rel | Label |
| --- | --- | --- | --- |
| WEB-01 | Pages: home, for libraries, for schools, for authors, about, help, contact, privacy, terms | R1 | D |
| WEB-02 | Public book, author and library pages, rendered on the server with structured data | R1 | D |
| WEB-03 | Checkout and membership payment pages for mobile hand-off | R1 | P |
| WEB-04 | Search engine and answer engine optimisation (SEO, AEO) | R1 | D |

docs/REQUIREMENTS_NON_FUNCTIONAL.md

# Non-functional requirements

How well the product must work. Every target here is **proposed** unless marked **decided**, and is checked by a test, a dashboard or an alert. Targets apply to production at release 1 scale (below).

## Release 1 scale assumptions (proposed)

| Measure | Target |
| --- | --- |
| Registered accounts | 500,000 |
| Daily active people | 50,000 |
| People reading at the same time, peak | 10,000 |
| Libraries and schools | 2,000 |
| Books in all catalogues | 5 million records |
| Desk transactions, peak | 50 per second across the platform |
| Checkouts, peak | 20 per second |

Design for 10 times these numbers without a redesign; scale out, not up.

## Performance

| Area | Target |
| --- | --- |
| API read requests (p95, server time) | under 300 ms |
| API write requests (p95) | under 800 ms |
| Desk scan to confirmation (p95, online) | under 1 second |
| Search results (p95) | under 500 ms |
| E-book opens, already downloaded | under 1 second |
| E-book opens, streamed, first page | under 3 seconds on a 3G-class connection |
| Mobile app cold start on a mid-range Android phone | under 3 seconds |
| Web pages: Core Web Vitals "good" thresholds (LCP 2.5 s, INP 200 ms, CLS 0.1) at the 75th percentile | met on public and reader pages |
| Low-data mode: home screen transfer | under 300 KB |
| Default timeout between services | 2 seconds (decided as proposal in plan) |

## Availability and recovery

| Area | Target |
| --- | --- |
| Reading, lending, sign-in, checkout | 99.9% a month (about 43 minutes of downtime) |
| Everything else | 99.5% a month |
| Recovery point objective (data that can be lost) | 15 minutes |
| Recovery time objective (time to restore service) | 4 hours |
| Backups | Continuous write-ahead log archive plus daily full backups, kept 35 days, restored and tested monthly |
| Degraded mode | If a non-core service fails, core journeys still work (for example, reading works if `recommendations` is down) |
| Offline | Downloaded books and notes work offline for 30 days; the desk shows a clear paused state |

## Scalability

- Every service is stateless behind the gateway and scales horizontally in Kubernetes.
- Bursty work (imports, media conversion, scans, emails) goes through RabbitMQ so bursts form a queue, not a spike.
- Databases: one per service; read replicas for read-heavy services (`books`, `search` source data, `reading`).
- Per-tenant fairness: rate limits per tenant and per user at the gateway, so one library's import can't slow others.

## Security (decided: details in [SECURITY_AND_PRIVACY.md](#doc-security-and-privacy))

- TLS 1.2+ everywhere, including between services.
- Data encrypted at rest: databases, object storage, backups.
- Passwords hashed with Argon2id. Access tokens 10 minutes; refresh tokens rotate on every use.
- Deny by default; every service checks role and ownership, never only the gateway.
- Dependencies scanned in CI; critical vulnerabilities fixed within 7 days.
- Audit log for every sensitive action, append-only.

## Privacy

- No personal data in logs, traces, metrics labels, events or error reports.
- Data minimisation: collect only what a feature needs.
- Account deletion: 30-day wait, then erasure of personal data; financial records kept as long as the law requires, without the profile (decided).
- Children's data: stricter defaults, parental consent, no marketing (see security doc).
- Data residency: decided with the launch country (open question).

## Accessibility (decided)

- WCAG 2.2 AA on every screen of every app.
- Touch targets at least 44 by 44 px on mobile.
- Works at 200% text size and at 320 px width.
- Automated accessibility checks in CI for web; manual screen-reader checks (VoiceOver, TalkBack, NVDA) before each release.

## Compatibility

| Platform | Supported |
| --- | --- |
| Web | Last two versions of Chrome, Edge, Firefox and Safari |
| Android | Android 8.0 and later; tested on low-memory devices (2 GB RAM) |
| iOS | Last two major versions |
| Desktop | Windows 10+, macOS 13+, Ubuntu 22.04+ |
| Barcode scanners | Any USB scanner that works as a keyboard |

## Internationalisation

- All text in translation files from day one; no text in images.
- Layouts allow text 40% longer than English.
- Money, dates and numbers formatted by locale; currency stored with every amount.
- Right-to-left layout ready, even if no right-to-left language launches first.

## Maintainability

- Each service builds, tests and deploys on its own.
- Contracts checked with `buf lint` and `buf breaking`, and OpenAPI diff, on every change.
- Test coverage: business logic at least 80% line coverage; every endpoint has a contract test.
- A new developer runs a service locally in under 30 minutes using `make dev`.

## Observability (decided: details in [OBSERVABILITY.md](#doc-observability))

- Every service sends traces, metrics and logs through the OpenTelemetry Collector from its first version.
- Every log line carries the trace ID.
- Each service has dashboards and alerts on its service level objectives.

## Data retention (proposed)

| Data | Kept |
| --- | --- |
| Reading progress | While the account exists |
| Notes | While the account exists |
| Loans and reservations history | 2 years, then anonymised |
| Orders, payments, invoices, ledger | As tax law requires (commonly 6 to 7 years; set per country) |
| Audit log | 7 years |
| Application logs | 30 days |
| Traces | 7 days |
| Identity check results (not the ID itself) | While the author account exists, plus the legal minimum |
| School attendance records | While the school account exists |

docs/PAYMENTS_AND_LEDGER.md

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
| `cash:provider` | 1,080 |  |
| `payable:seller:author` |  | 980 |
| `revenue:service_fee` |  | 100 |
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

docs/ROADMAP.md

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

Build in vertical slices: each slice is a journey someone can use end to end, tested before the next starts.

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

- \[ \] Launch country, currency and payment provider chosen
- \[ \] Legal review of children's data, terms and privacy for that country
- \[ \] Readium LCP production certificate obtained, or copy protection deferred
- \[ \] Penetration test with no open critical or high findings
- \[ \] Accessibility audit passed (WCAG 2.2 AA)
- \[ \] Disaster recovery restore tested within the RTO
- \[ \] At least one pilot library, one school and five authors onboarded

docs/OPEN_QUESTIONS.md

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

docs/GLOSSARY.md

# Glossary

Use these words in code, docs and the interface. The interface words also appear in the design doc's Content and terms tab.

| Term | Meaning | In code |
| --- | --- | --- |
| Account | One person's sign-in, for life | `account`, owned by `auth` and `users` |
| Account type | Reader, author, library or school, chosen in the switcher | `account_type` |
| Active member | A member who borrowed, read or signed in during the last 30 days | `active_member` |
| Assigned reading | A book a teacher set for a class or student, with a due date | `assignment` (`classroom`) |
| Branch | One physical place of a library | `branch` |
| Class | Students taught together; at a university, a course | `class` (`classroom`) |
| Class licence | A licence for every student in one class for a term or year | `licence.type = class` |
| Class materials | Documents, e-books and links a teacher shares with a class | `material` |
| Copy | One physical item of a printed book, with a barcode | `copy` (`borrow`) |
| Desk | Where librarians lend and take back books | – |
| Free read | One of three free books a free account can open in 21 days | `free_read` |
| Graduated | A student who finished at the school; keeps their account, loses student privileges | `membership.status = graduated` |
| Hard copy | A printed copy collected from a library | – |
| Licence | What a library or school buys to lend an author's e-book: one copy, pay per read, whole library, class | `licence` |
| Loan | A book a reader has borrowed | `loan` |
| Member | A reader who has joined a library or school | `member` |
| Membership | A reader's place in a library or school | `membership` |
| Pen name | The name an author publishes under | `pen_name` |
| Plan | What a library or school pays the platform for; also a library's membership option for readers | `platform_plan`, `membership_plan` |
| Queue | Readers waiting for a one-copy e-book | `queue_entry` |
| Reservation | A copy kept for a reader to collect | `reservation` |
| Seller | The library, school or author that receives the money for a sale | `seller_tenant_id` |
| Service fee | The platform's fee added to a sale | `service_fee` |
| Soft copy | A digital copy opened in the app | – |
| Tenant | An organisation that owns data: an author organisation, a library or a school | `tenant`, `tenant_id` |
| Two-step sign-in | A code needed after the password | `mfa` |

docs/ARCHITECTURE.md

# Architecture

Bibliotheca is a set of independent services, each owning its own data, behind one gateway, used by five client apps. This doc is the map; [SYSTEM_DESIGN.md](#doc-system-design) walks through the main flows, and [SERVICES.md](#doc-services) describes each service.

## Principles (decided unless marked)

1. **Microservices, database per service.** No service reads another's database.
2. **Contracts first.** Every REST API, event and job is defined in `contracts/` and versioned.
3. **REST for questions that need an answer now; Kafka for facts that happened; RabbitMQ for one job done by one worker** (proposed).
4. **Tenants are organisations.** Author organisations, libraries and schools are tenants; readers are users who join them.
5. **Events carry IDs, not personal data**, so erasing an account doesn't mean rewriting event history (proposed).
6. **Deny by default.** Every service checks role and ownership itself.
7. **Observable from the first version**: OpenTelemetry traces, metrics and logs.
8. **Boring where possible.** Use proven open-source parts for gateways, search indexes, media servers and DRM instead of building them ([SYSTEMS.md](#doc-systems)).

## System context

```mermaid
flowchart LR
  reader([Reader / parent / student])
  author([Author])
  librarian([Library staff])
  school([School admin / teacher])
  staff([Platform staff])
  visitor([Visitor])

  subgraph Bibliotheca
    mkt[Marketing website]
    app[Bibliotheca app\nweb · desktop · mobile]
    admin[Staff admin]
    backend[(Services)]
  end

  pay[Payment provider]
  idv[Identity check provider]
  mail[Email and SMS providers]
  push[Push services\nFCM · APNs]
  isbn[ISBN look-up sources]
  lcp[EDRLab LCP\ncertificates]

  visitor --> mkt
  reader & author & librarian & school --> app
  staff --> admin
  mkt & app & admin --> backend
  backend --> pay & idv & mail & push & isbn
  backend -.-> lcp
```

## Containers

```mermaid
flowchart TB
  subgraph clients [Clients]
    MKT[clients/marketing\nNext.js, server-rendered]
    WEB[clients/web\nNext.js]
    DESK[clients/desktop\nTauri wraps web]
    MOB[clients/mobile\nKotlin, Compose Multiplatform]
    ADM[clients/admin\nNext.js, internal]
  end

  GW[gateway\nEnvoy: routing, rate limits, JWT check, trace start]
  ADMGW[admin gateway\nseparate domain, IP allowlist]

  subgraph core [Core services]
    AUTH[auth] --- USERS[users]
    LIB[library] --- MEM[membership]
    BOOKS[books] --- AUTHORS[authors]
    BORROW[borrow] --- READING[reading] --- NOTES[notes]
    CLASS[classroom]
    SEARCH[search]
    FILES[files]
  end

  subgraph money [Money]
    STORE[store] --- INV[inventory]
    PAY[payments] --- LEDGER[ledger] --- INVOICE[invoice]
  end

  subgraph comms [Communication]
    NOTIF[notification] --- EMAIL[email]
    SUPPORT[support]
  end

  subgraph platform [Platform]
    AUDIT[audit]
    ANALYTICS[analytics]
  end

  KAFKA[(Kafka\nevents)]
  RMQ[(RabbitMQ\njobs)]
  OBJ[(Object storage\nS3-compatible)]
  OTEL[OpenTelemetry Collector]

  MKT & WEB & DESK & MOB --> GW
  ADM --> ADMGW
  GW & ADMGW --> AUTH & USERS & LIB & MEM & BOOKS & AUTHORS & BORROW & READING & NOTES & CLASS & SEARCH & FILES & STORE & PAY & NOTIF & SUPPORT
  core & money & comms --> KAFKA
  KAFKA --> ANALYTICS & AUDIT & SEARCH & NOTIF
  FILES & SEARCH & NOTIF --> RMQ
  FILES --> OBJ
```

Later batches add `chat`, `room`, `awards`, `marketing`, `integrations`, `media`, `video`, `voice`, `recommendations` and `translations` without changing this shape.

## Tenancy

| Concept | Where it lives | Rule |
| --- | --- | --- |
| Account (person) | `auth` (credentials), `users` (profile, family links) | One per person, never tenant-owned |
| Tenant | `library` owns tenants of type `library` and `school`; `authors` owns tenants of type `author` | Every tenant-owned row carries `tenant_id` |
| Role in a tenant | `users` (staff and school roles), `membership` (readers), `classroom` (class roles) | A person can hold roles in many tenants |
| Isolation | PostgreSQL row-level security on `tenant_id`, set per request from the token | Staff tokens are scoped to one tenant at a time; reader tokens are not, so a reader sees their own records across tenants |

## Data stores

| Store | Used by | Why |
| --- | --- | --- |
| PostgreSQL | Most services (`library` with PostGIS for "near me") | Strict rules, transactions, row-level security |
| MongoDB | `chat`, `notes`, `reading`, `notification`, `recommendations` | Flexible documents, high write volume |
| Redis | `gateway` rate limits, caches, desk sessions | Fast counters and short-lived data |
| Tantivy index | `search` | Full-text search, built by a Rust worker |
| Object storage (S3-compatible) | `files`, `media` | Books, covers, documents, audio, video |
| Kafka | Events between services | Durable facts many services listen to |
| RabbitMQ | Jobs | One job for one worker, with retries and dead-letter queues |

## Communication rules

| Need | Use | Example |
| --- | --- | --- |
| Caller needs an answer now | REST over HTTP (JSON), via service-to-service authentication | `borrow` asks `membership` if a member is active |
| Something happened that others may care about | Kafka event, published through an outbox | `borrow.loan.started.v1` |
| A unit of work for one worker | RabbitMQ job | `files.scan.requested.v1` |

Timeouts default to 2 seconds; retries only on idempotent calls, with backoff and jitter; circuit breakers around every downstream call.

## Clients

One Bibliotheca app per platform shows the interface for the active account type. See [CLIENTS.md](#doc-clients).

| Client | Talks to | Notes |
| --- | --- | --- |
| Marketing website | Public read-only APIs through the gateway | Server-rendered for search engines |
| Web app | Gateway | Account types as feature modules |
| Desktop app | Gateway | Tauri shell around the web app; scanner and offline helpers |
| Mobile app | Gateway | Kotlin; offline database for downloads, notes and desk queue display |
| Staff admin | Admin gateway | Separate domain, two-step sign-in, IP allowlist |

## Cross-cutting

- **Security:** [SECURITY_AND_PRIVACY.md](#doc-security-and-privacy)
- **Infrastructure:** [CLOUD_INFRASTRUCTURE.md](#doc-cloud-infrastructure)
- **Observability:** [OBSERVABILITY.md](#doc-observability)
- **Decisions and reasons:** [adr/](#doc-adr-readme)

docs/SYSTEM_DESIGN.md

# System design

How the main flows work across services, with the decisions that keep them correct under load and failure. Read [ARCHITECTURE.md](#doc-architecture) first.

## 1. Sign-in and account switching

```mermaid
sequenceDiagram
  participant C as Client
  participant G as gateway
  participant A as auth
  participant U as users
  C->>G: POST /v1/sessions (email, password)
  G->>A: forward
  A-->>C: mfa_required (if the role needs it)
  C->>A: POST /v1/sessions/mfa (code)
  A->>U: GET roles for account
  A-->>C: access token (10 min) + refresh token (rotating)
  C->>A: POST /v1/sessions/switch (tenant, role)
  A-->>C: new access token scoped to that tenant
```

- The access token carries the account ID and, for staff and school roles, one active `tenant_id` and role. Reader tokens carry no tenant.
- Switching account type issues a new token; there is no "super token" with every role.
- Pupil sign-in: the school code plus a signed QR card token or picture password creates a session bound to that device, with a short refresh lifetime. A lost card is revoked by the school.

## 2. Joining a library

1. Client calls `search` or `library` (`GET /v1/libraries?near=lat,lng`), which uses PostGIS.
2. Free plan: `membership` creates an active membership and publishes `membership.started.v1`.
3. Paid plan: `membership` creates a pending membership and calls `store` to start checkout; on `payments.payment.succeeded.v1` it becomes active.
4. `notification` sends the welcome; the card's code is a signed token, not the membership ID.

## 3. Reserving and lending a printed copy

```mermaid
sequenceDiagram
  participant R as Reader app
  participant B as borrow
  participant M as membership
  participant N as notification
  participant D as Desk
  R->>B: POST /v1/reservations (book, branch)
  B->>M: is member active? (cached 60 s)
  B-->>R: reservation waiting (position)
  Note over B: copy returned → assign to first waiting
  B->>N: borrow.hold.ready.v1
  D->>B: POST /v1/loans (card token, copy barcode)
  B->>B: single active loan per copy (unique partial index)
  B-->>D: loan started, due date
```

- A partial unique index on `loans(copy_id) WHERE returned_at IS NULL` guarantees one active loan per copy, even with two desks scanning at once.
- Desk requests carry an idempotency key, so a double scan never creates two loans.
- Renewal is refused if any reservation waits for the book.
- Offline desk: lending is paused (decided). The desk shows the paused state; it does not queue loans locally in R1.

## 4. Opening a digital book

1. Client asks `borrow` for access: `POST /v1/access` with the book format.
2. `borrow` checks the rule in order: owned by the reader → library's own digital book with active membership → class licence for the student's class → licence seat (one copy: free seat or queue) → free read.
3. If allowed, `borrow` records the access and asks `files` for a short-lived link (5 minutes). For copy-protected books on apps, `files` returns a Readium LCP licence bound to the reader and device (up to 5 devices).
4. The client downloads, opens, and reports progress to `reading`.
5. Offline: the client keeps the licence and must check in within 30 days.

Web reader: Readium LCP targets reading apps. The web reader streams resources through short-lived signed URLs, renders in a canvas or sandboxed frame, disables printing and adds a name watermark for protected school material. This is a deterrent, not full protection (open question 18).

## 5. Checkout

The `store` orchestrates a saga; see [PAYMENTS_AND_LEDGER.md](#doc-payments-and-ledger). Key points:

- Stock holds expire after 15 minutes, by a scheduled job in `inventory`.
- Idempotency keys on every payment and order call.
- The webhook from the payment provider is the source of truth for "paid", not the client's redirect.

## 6. Publishing a book

1. Author uploads files to `files` (pre-signed upload URL). A job scans for viruses, checks type and size, and reads EPUB or PDF metadata (Rust worker).
2. Author completes details in `books`; submits; status becomes `in_review`.
3. Staff review in the admin app. In R1 the similar-text check is manual; in B6 a Rust worker runs it on submission.
4. On approval `books` publishes `books.book.published.v1`; `search` indexes it, `store` lists it, `borrow` enables licences.

## 7. Schools

```mermaid
sequenceDiagram
  participant SA as School admin
  participant C as classroom
  participant U as users
  participant N as notification
  participant T as Teacher
  participant S as Student
  SA->>C: import classes and students (file)
  C->>C: job validates rows, reports errors
  C->>U: find accounts by email or phone
  C->>N: invite or "activate your membership?"
  S->>C: accept → enrolment active
  T->>C: POST /v1/classes/{id}/assignments
  C->>N: classroom.assignment.created.v1
  S->>C: GET /v1/me/school (reading due, materials)
```

- `classroom` owns levels, classes, enrolments, assignments, materials, rules and school reports.
- The school library reuses `library` (as a tenant of type `school`), `borrow` and `books`.
- Class licences are bought through `store`; `borrow` grants access to enrolled students while the enrolment and licence are active.
- Graduation: `classroom` sets enrolments to `graduated`, publishes `classroom.student.graduated.v1`; `borrow` revokes class access; the attendance record stays.
- Transfer: the sending school starts it, the receiving school accepts, and `classroom` moves the profile; history stays with the person.
- Parent views read assignment status from `classroom`, filtered by the school's parent access rule.

## 8. Notifications

1. Services publish domain events (never "send email" commands across services).
2. `notification` decides who, which channel and when, respecting preferences and quiet hours.
3. It queues jobs: `email.send.v1` for `email`, push jobs for FCM and APNs. Urgent and bulk use separate queues.

## 9. Search indexing

- `search` listens to `books.*`, `borrow.copy.*` and `library.*` events, and queues indexing jobs for its Rust worker.
- Availability is updated by events within seconds; it is a hint, and `borrow` is checked again before reserving.

## 10. Reading sync

- Clients send progress at most every 30 seconds and on close; `reading` keeps the furthest position per device and resolves by the latest timestamp, prompting "Continue from page 112?" when devices disagree.
- `reading` publishes a daily summary per reader (`reading.daily.completed.v1`) for `analytics`, and `awards` in B3.

## Consistency and failure

| Concern | Approach |
| --- | --- |
| Publishing events reliably | Transactional outbox per service; a relay publishes and keeps the `traceparent` |
| Consuming twice | Every consumer records processed event IDs (idempotent) |
| A service is down | Circuit breaker; the caller degrades (for example, show "availability unknown") |
| Long workflows | Sagas with explicit compensations (checkout, transfer) |
| Jobs failing | Retries with growing delays, then a dead-letter queue that alerts staff |
| Clock-dependent rules (due dates, holds) | Server time in UTC; scheduled jobs are idempotent |

## Capacity sketch (release 1 assumptions)

- 10,000 concurrent readers sending progress every 30 seconds ≈ 330 writes per second to `reading` (MongoDB handles this on a small replica set).
- 5 million catalogue records at about 2 KB each ≈ 10 GB in `books`; the search index is of similar size.
- E-books average 2 MB; 100,000 titles ≈ 200 GB of object storage, before covers and backups.

docs/SERVICES.md

# Services

Every service in `services/`: what it owns, where its data lives, its language, and when it ships. Each service is a system on its own (decided): its own repo folder, database, Dockerfile, CI pipeline and deployment.

Labels: services and their purposes are decided unless marked **P** (proposed).

## Catalogue

| Service | Owns | Store | Language | Release |
| --- | --- | --- | --- | --- |
| `gateway` | Routing, rate limits, JWT check, CORS, trace start | Redis | Envoy (config) | R1 |
| `auth` | Credentials, sessions, tokens, two-step sign-in, pupil QR and picture-password sign-in | PostgreSQL | Java | R1 |
| `users` | People, profiles, preferences, family links, staff and school role grants, account deletion | PostgreSQL | Java | R1 |
| `library` | Tenants of type library and school, branches, verification, platform plans, active-member counts | PostgreSQL + PostGIS | Java | R1 |
| `membership` | Library membership plans, members, renewals, membership cards, sponsored groups (B3) | PostgreSQL | Java | R1 |
| `books` | Books, formats, contributors, rights, approvals, reviews and ratings | PostgreSQL | Java | R1 |
| `authors` | Author tenants, profiles, pen names, identity check results, claims | PostgreSQL | Java | R1 |
| `borrow` | Copies, reservations, loans, renewals, fines, digital access, licence seats and queues | PostgreSQL | Java | R1 |
| `files` | File records, uploads, checks, short-lived links, LCP licences | PostgreSQL + object storage | Java API, Rust workers | R1 |
| `reading` | Reading progress, sync, daily summaries | MongoDB | Java | R1 |
| `notes` | Highlights, notes, bookmarks, exports | MongoDB | Java | R1 |
| `search` | Public index of every catalogue | Tantivy | Rust | R1 |
| `store` | Baskets, checkout saga, orders per seller, licence sales, splits, discounts (B3) | PostgreSQL | Java | R1 |
| `inventory` | Print stock for sale per branch, holds | PostgreSQL | Java | R1 |
| `payments` | Charges, subscriptions, refunds, payouts, provider webhooks | PostgreSQL | Java | R1 |
| `invoice` | Numbered invoices and receipts | PostgreSQL | Java | R1 |
| `ledger` | Double-entry, append-only money records | PostgreSQL | Java | R1 |
| `notification` | Who, which channel, when; preferences, quiet hours, in-app inbox, push | MongoDB | Java | R1 |
| `email` | Sending email and delivery history | PostgreSQL | Java | R1 |
| `support` | Tickets, abuse reports, moderation actions, appeals, takedowns | PostgreSQL | Java | R1 |
| `audit` | Append-only record of sensitive actions | PostgreSQL | Java | R1 |
| `classroom` **P** | Levels, classes, enrolments, assignments, materials, school rules, transfers, graduation, school reports | PostgreSQL | Java | R1 |
| `analytics` | Dashboards built from events | PostgreSQL (columnar extension or ClickHouse later) | Java | R1 basic |
| `chat` | Conversations, messages, shared inboxes, message requests | MongoDB | Java (virtual threads) | B2 |
| `room` | Book clubs, schedules, chapter discussions, spoiler hiding | PostgreSQL | Java | B2 |
| `awards` | Goals, streaks, badges, challenges | PostgreSQL | Java | B3 |
| `marketing` | Campaigns, promotions, paid placements | PostgreSQL | Java | B3 |
| `integrations` **P** | API keys, webhook subscriptions, signed deliveries, delivery log | PostgreSQL | Java | B4 |
| `media` | Audio (`media/audio`) and video (`media/video`) conversion and streaming | PostgreSQL + object storage | Java API, Rust workers (ffmpeg) | B5 |
| `video` | Video calls and live events (through a media server) | PostgreSQL | Java | B5 |
| `voice` | Voice calls (separate from `video` so one failing doesn't stop the other) | PostgreSQL | Java | B5 |
| `recommendations` | Suggestions with reasons | MongoDB | Python | B6 |
| `translations` | Machine translation with permission | PostgreSQL + object storage | Python | B6 |

## Release 1 service details

For each service: main REST resources (all under `/v1`), events it publishes, and events it listens to. Event names below drop the `.v1` suffix for space; the full list with versions is in [EVENTS_AND_JOBS.md](#doc-events-and-jobs).

| Service | Main resources | Publishes | Listens to |
| --- | --- | --- | --- |
| `auth` | `sessions`, `mfa`, `passwords`, `pupil-sessions`, `devices` | `auth.account.registered`, `auth.session.started` | `users.account.deleted` |
| `users` | `me`, `people`, `families`, `children`, `consents`, `role-grants`, `deletions`, `exports` | `users.account.suspended`, `users.account.deleted`, `users.family.changed`, `users.role.granted` | `auth.account.registered` |
| `library` | `tenants`, `applications`, `branches`, `plans`, `loan-rules`, `staff-invitations` | `library.application.decided`, `library.plan.lapsed`, `library.plan.changed` | `payments.subscription.*`, `membership.active-count.changed` |
| `membership` | `membership-plans`, `memberships`, `cards` | `membership.started`, `membership.ended`, `membership.active-count.changed` | `payments.payment.succeeded`, `library.plan.lapsed` |
| `books` | `books`, `formats`, `contributors`, `rights`, `submissions`, `reviews`, `imports` | `books.book.published`, `books.book.withdrawn`, `books.book.hidden` | `support.content.actioned` |
| `authors` | `authors`, `identity-checks`, `claims`, `pen-names` | `authors.identity.verified`, `authors.identity.failed` | `users.account.deleted` |
| `borrow` | `copies`, `reservations`, `loans`, `renewals`, `fines`, `access`, `licences`, `queues` | `borrow.loan.started`, `borrow.book.returned`, `borrow.hold.ready`, `borrow.queue.turn`, `borrow.copy.availability-changed` | `store.order.completed`, `classroom.enrolment.*`, `membership.*`, `books.book.withdrawn` |
| `files` | `uploads`, `files`, `links`, `lcp-licences` | `files.file.ready`, `files.file.blocked` | – |
| `reading` | `progress`, `sessions` | `reading.daily.completed`, `reading.book.finished` | – |
| `notes` | `notes`, `highlights`, `bookmarks`, `exports` | – | `users.account.deleted` |
| `search` | `search`, `suggest` | – | `books.*`, `borrow.copy.availability-changed`, `library.*` |
| `store` | `baskets`, `checkouts`, `orders`, `refunds`, `splits` | `store.order.completed`, `store.order.refunded` | `payments.payment.*`, `inventory.hold.expired` |
| `inventory` | `stock`, `holds` | `inventory.hold.expired` | `store.order.completed` |
| `payments` | `charges`, `subscriptions`, `payouts`, `webhooks` | `payments.payment.succeeded`, `payments.payment.failed`, `payments.payment.refunded`, `payments.subscription.*`, `payments.payout.*` | `store.*` |
| `invoice` | `invoices` | `invoice.issued` | `payments.payment.succeeded`, `payments.payment.refunded` |
| `ledger` | `entries`, `balances` (internal) | – | `payments.*`, `store.*` |
| `notification` | `inbox`, `preferences`, `devices` | – | most domain events |
| `email` | internal only | `email.delivery.failed` | job `email.send` |
| `support` | `tickets`, `reports`, `actions`, `appeals` | `support.content.actioned`, `support.report.created` | – |
| `audit` | `audit-events` (staff admin only) | – | `audit.*` and sensitive events |
| `classroom` | `levels`, `classes`, `enrolments`, `imports`, `assignments`, `materials`, `rules`, `transfers`, `reports`, `me/school` | `classroom.enrolment.activated`, `classroom.assignment.created`, `classroom.student.graduated`, `classroom.student.transferred` | `users.account.deleted`, `store.order.completed` (class licences) |
| `analytics` | `dashboards/*` (read only) | – | all domain events |

## Ownership boundaries that are easy to get wrong

- **`auth` vs `users`:** `auth` owns *how you prove who you are*; `users` owns *who you are* and which roles you hold (proposed, matches Group A proposals).
- **`notification` vs `email`:** `notification` decides; `email` only sends.
- **`library` vs `classroom`:** a school is a tenant in `library`; everything about classes and teaching is in `classroom`.
- **`borrow` vs `store`:** `store` sells licences; `borrow` enforces who can open what, right now.
- **`files` vs `books`:** `books` keeps the file ID; `files` keeps the file and decides who may download it, after asking the owning service.

## Per-service checklist

Every service has, before its first deploy:

- \[ \] OpenAPI spec and Protobuf messages in `contracts/`
- \[ \] Its own database and migrations
- \[ \] Outbox table (if it publishes) and processed-events table (if it consumes)
- \[ \] Health (`/healthz`), readiness (`/readyz`) and metrics endpoints
- \[ \] OpenTelemetry agent or SDK configured
- \[ \] Dockerfile, Helm chart values, CI pipeline filtered to its folder
- \[ \] Dashboards and alerts for its service level objectives
- \[ \] A runbook in `docs/runbooks/`

docs/SYSTEMS.md

# Systems: build or use

Which parts we build in-house and which proven open-source or third-party systems we use. Rule: build what makes Bibliotheca different (lending, licences, schools, the triangle); use proven systems for commodity infrastructure.

## Use (open source, self-hosted)

| Need | System | Status | Notes |
| --- | --- | --- | --- |
| API gateway | Envoy | P | Rust (Pingora) only if Envoy proves too slow |
| Event streaming | Apache Kafka (KRaft mode) | D |  |
| Job queue | RabbitMQ | D | Custom workers consume |
| Relational database | PostgreSQL, PostGIS | D |  |
| Document database | MongoDB | D | Only for the services listed in ARCHITECTURE.md |
| Cache | Redis (or Valkey) | D |  |
| Search index | Tantivy (library) | P | Inside the Rust `search` service |
| Object storage | SeaweedFS or Ceph RGW | P | **Not MinIO:** its community edition stopped publishing binaries in October 2025 and entered maintenance mode in December 2025 |
| Copy protection | Readium LCP (license server is open source, BSD-3) | D | Production use needs an EDRLab certificate and a yearly fee; see below |
| E-book rendering | Readium toolkits (Kotlin, Swift, web) | P | Readium Kotlin and Swift toolkits on mobile; Readium web toolkit in the browser |
| Media conversion | ffmpeg, controlled by Rust | P | B5 |
| Calls and live events | LiveKit or mediasoup | P | B5; LiveKit preferred for built-in recording and SDKs |
| Authorisation server | Spring Authorization Server | P | Inside `auth`; OAuth 2.1 and OpenID Connect |
| Container platform | Kubernetes | D |  |
| Telemetry | OpenTelemetry Collector, Grafana Tempo, Prometheus, Grafana | D |  |
| Logs | Grafana Loki | P | Open question 21 |
| Errors | Sentry | D | Errors only, tagged with trace ID |
| Contract tooling | buf (Protobuf), an OpenAPI linter and diff tool | P |  |
| Secrets | Kubernetes secrets sealed with SOPS or External Secrets | P |  |
| GitOps delivery | Argo CD | P |  |
| Infrastructure as code | OpenTofu or Terraform | P |  |

## Use (third-party services)

| Need | Options | Status |
| --- | --- | --- |
| Email | Resend | D |
| Payments | Depends on the launch country (for example Paystack or Flutterwave in Nigeria; Stripe elsewhere) | Open |
| Identity checks for authors | A provider for ID and selfie checks in the launch country | Open |
| SMS | A provider with local delivery in the launch country | Open |
| Push notifications | Firebase Cloud Messaging, Apple Push Notification service | P |
| Maps and geocoding | OpenStreetMap tiles with a hosted tile provider, or a commercial maps API | Open |
| ISBN look-up | Open Library API first, then commercial sources if coverage is poor | P |

## Build (in-house)

| System | Why we build it |
| --- | --- |
| Lending, reservations, licences and queues (`borrow`) | The core of the product; no off-the-shelf system fits multi-tenant libraries plus schools plus authors |
| Schools (`classroom`) | The school model is ours: classes, assignments, soft and hard copies, graduation |
| Store, splits and service fees (`store`) | Our pricing model |
| Ledger | Small, critical and simple; double-entry rules are well known |
| Catalogue and approvals (`books`, `authors`) | Our rights, approvals and tenancy model |
| Notification routing | Our preferences, quiet hours and children's rules |
| Rust workers (search, files, import, similar-text) | Performance-critical; built on open libraries |

## Readium LCP: what it costs and needs

- The reference license server is open source, but production licences must be signed with a certificate from EDRLab, which certifies every server and reading app.
- EDRLab's pricing pages describe a yearly certification fee; one page also describes licence batches at a small per-transaction cost. Confirm current pricing with EDRLab before release 1.
- Organisations from countries on EDRLab's low-income list get a discount. Check whether the launch country qualifies.
- Production-grade client libraries are provided by EDRLab after signing their terms, not from the public repository.

If certification isn't ready for release 1, launch with copy protection off (authors are told) and turn it on later; the reading flow is designed for both.

docs/DATA_MODEL.md

# Data model

Conventions every service follows, then the main tables of each release 1 service. Each service owns its tables; names in different services may repeat (for example, `borrow` keeps its own copy of what it needs about a book).

## Conventions (decided unless marked)

| Rule | Detail |
| --- | --- |
| IDs | UUIDv7 (time-ordered), generated by the service |
| Time | `timestamptz`, stored in UTC; columns end in `_at` |
| Tenancy | Tenant-owned tables have `tenant_id uuid not null`, with row-level security (proposed) |
| Money | `amount_minor bigint` plus `currency char(3)`; never floating point |
| Names | Tables plural snake_case (`loans`); columns snake_case; foreign keys `<thing>_id` |
| Statuses | `text` with a `check` constraint listing allowed values, not database enums (easier migrations) |
| Soft delete | Not by default. Use a status (`withdrawn`, `ended`) where the business needs history; erase personal data for real |
| Audit columns | `created_at`, `updated_at`, and `created_by` where a person acts |
| Optimistic locking | `version integer` on rows edited by people |
| Flexible fields | `jsonb`, only for data no rule depends on |
| Outbox | Every publishing service has `outbox(id, topic, key, payload, traceparent, created_at, published_at)` |
| Inbox | Every consuming service has `processed_events(event_id primary key, processed_at)` |
| Migrations | Flyway (Java), forward-only, safe with the previous version still running (expand, then contract) |
| Personal data | Marked in a `PERSONAL_DATA.md` per service so erasure jobs know what to delete |

### Row-level security pattern (proposed)

```sql
alter table loans enable row level security;
create policy tenant_isolation on loans
  using (tenant_id = current_setting('app.tenant_id')::uuid);
-- set per transaction from the verified token:
-- set local app.tenant_id = '…';
```

Reader requests that span tenants (a reader's own loans in every library) use a separate policy keyed on `app.account_id`, never by turning security off.

## `auth`

| Table | Key columns |
| --- | --- |
| `credentials` | `account_id`, `email` (unique, case-insensitive), `password_hash` (Argon2id), `email_verified_at` |
| `mfa_factors` | `account_id`, `type` (totp, backup_codes), `secret_encrypted`, `confirmed_at` |
| `sessions` | `id`, `account_id`, `device_id`, `refresh_token_hash`, `expires_at`, `revoked_at` |
| `pupil_credentials` | `account_id`, `tenant_id`, `school_code`, `qr_token_hash`, `picture_password_hash`, `revoked_at` |
| `password_resets` | `token_hash`, `account_id`, `expires_at`, `used_at` |

## `users`

| Table | Key columns |
| --- | --- |
| `accounts` | `id`, `status` (invited, active, suspended, being_deleted, deleted), `deletion_requested_at` |
| `profiles` | `account_id`, `display_name`, `language`, `country`, `birth_year` (children only, for age rules) |
| `families` | `id`; `family_members(family_id, account_id, role: parent \\| child)` |
| `child_settings` | `child_account_id`, `age_range`, `daily_goal_minutes`, `approve_purchases`, `approve_clubs` |
| `consents` | `id`, `account_id`, `subject_account_id`, `type`, `given_at`, `withdrawn_at` |
| `role_grants` | `account_id`, `tenant_id`, `role` (library_owner, manager, librarian, school_admin, school_librarian, teacher, author_owner, author_member), `granted_at`, `revoked_at` |
| `preferences` | `account_id`, accessibility, low_data_mode, privacy settings |

## `library`

| Table | Key columns |
| --- | --- |
| `tenants` | `id`, `type` (library, school), `name`, `country`, `status` (draft, submitted, in_review, needs_information, approved, rejected) |
| `applications` | `tenant_id`, `submitted_at`, `decided_at`, `decided_by`, `decision`, `reason` |
| `application_documents` | `application_id`, `file_id` |
| `branches` | `id`, `tenant_id`, `name`, `address`, `location geography(Point)`, `opening_hours jsonb` |
| `platform_plans` | `tenant_id`, `plan` (community, starter, growth, network, school_band_n), `status` (unpaid, active, grace, over_limit, restricted), `period_end_at` |
| `active_member_counts` | `tenant_id`, `day`, `count` |
| `loan_rules` | `tenant_id`, `loan_days`, `max_loans`, `max_renewals`, `collect_days`, `fines_enabled`, `fine_per_day_minor`, `currency` |

## `membership`

| Table | Key columns |
| --- | --- |
| `membership_plans` | `id`, `tenant_id`, `name`, `price_minor`, `currency`, `period` (month, year, term, free), `family` |
| `memberships` | `id`, `tenant_id`, `account_id`, `plan_id`, `status` (pending, active, payment_overdue, suspended, ended), `started_at`, `ends_at` |
| `membership_cards` | `membership_id`, `card_token_hash`, `issued_at`, `revoked_at` |

## `books`

| Table | Key columns |
| --- | --- |
| `books` | `id`, `tenant_id` (library, school or author), `title`, `subtitle`, `language`, `age_rating`, `status`, `description` |
| `book_formats` | `id`, `book_id`, `format` (print, ebook, audiobook, video), `isbn`, `file_id`, `copy_protected` |
| `book_contributors` | `book_id`, `name`, `role` (author, illustrator, narrator, translator), `author_id` |
| `book_rights` | `book_id`, `territories`, `licence_types_offered`, `free_reads_opt_in`, `public_domain` |
| `book_approvals` | `book_id`, `submitted_at`, `decision`, `reasons`, `reviewer_id` |
| `reviews` | `id`, `book_id`, `account_id`, `rating` (1–5), `text`, `status` (visible, hidden) |
| `imports` | `id`, `tenant_id`, `file_id`, `status`, `rows_total`, `rows_failed`, `report_file_id` |

## `borrow`

| Table | Key columns |
| --- | --- |
| `copies` | `id`, `tenant_id`, `book_id`, `branch_id`, `barcode` (unique per tenant), `status` (available, reserved, on_loan, overdue, lost, damaged) |
| `reservations` | `id`, `tenant_id`, `account_id`, `book_id`, `branch_id`, `copy_id`, `status` (waiting, ready, collected, expired, cancelled), `ready_at`, `collect_by` |
| `loans` | `id`, `tenant_id`, `account_id`, `copy_id`, `started_at`, `due_at`, `renewals`, `returned_at` — unique on `copy_id` where `returned_at is null` |
| `fines` | `id`, `loan_id`, `amount_minor`, `currency`, `status` (open, paid, waived) |
| `licences` | `id`, `tenant_id` (buyer), `book_format_id`, `type` (one_copy, pay_per_read, whole_library, class), `seats`, `class_id`, `starts_at`, `ends_at`, `monthly_cap_minor` |
| `queue_entries` | `licence_id`, `account_id`, `position`, `status` |
| `digital_access` | `id`, `account_id`, `book_format_id`, `basis` (owned, own_digital, class_licence, licence_seat, free_read), `granted_at`, `expires_at` |
| `free_read_periods` | `account_id`, `starts_at`, `ends_at`, `reads_used` |

## `classroom`

| Table | Key columns |
| --- | --- |
| `levels` | `id`, `tenant_id`, `name`, `kind` (primary, secondary, university), `order` |
| `classes` | `id`, `tenant_id`, `level_id`, `name`, `term_starts_at`, `term_ends_at`, `status` |
| `class_teachers` | `class_id`, `account_id` |
| `enrolments` | `id`, `tenant_id`, `class_id`, `account_id`, `status` (invited, waiting_to_activate, active, transferred, graduated, left, suspended), `started_at`, `ended_at` |
| `attendance_records` | `tenant_id`, `account_id`, `level`, `from`, `to`, `outcome` — kept after enrolment ends |
| `assignments` | `id`, `class_id`, `book_format_id`, `chapters`, `due_at`, `created_by` |
| `assignment_progress` | `assignment_id`, `account_id`, `status` (not_started, reading, finished, overdue), `updated_at` — fed from `reading` events |
| `materials` | `id`, `class_id`, `subject`, `kind` (document, ebook, link, video, audio), `file_id`, `url`, `rights_declared_at`, `status` |
| `school_rules` | `tenant_id`, `downloads_allowed`, `parent_access_university`, `age_ratings_by_level jsonb` |
| `transfers` | `id`, `account_id`, `from_tenant_id`, `to_tenant_id`, `status`, `requested_at`, `accepted_at` |
| `parent_links` | `student_account_id`, `parent_account_id`, `tenant_id`, `student_agreed_at` (university) |

## `store`, `payments`, `ledger`

See [PAYMENTS_AND_LEDGER.md](#doc-payments-and-ledger). Main tables: `baskets`, `basket_items`, `checkouts`, `orders` (one per seller), `order_lines` (price, fee rate, fee, split copy), `refunds`; `charges`, `subscriptions`, `payouts`, `provider_events`; `ledger_transactions`, `ledger_entries` (append-only, sum to zero per transaction and currency).

## MongoDB collections

| Service | Collection | Shape |
| --- | --- | --- |
| `reading` | `progress` | `{account_id, book_format_id, device_id, locator, percent, updated_at}` |
| `reading` | `daily_summaries` | `{account_id, day, minutes, books}` |
| `notes` | `annotations` | `{account_id, book_format_id, type: highlight\\|note\\|bookmark, locator, text, colour, updated_at}` |
| `notification` | `inbox` | `{account_id, type, payload_ids, read_at, created_at}` |

Locators follow the Readium locator model so positions are portable between web and mobile readers.

docs/API.md

# API

Rules every REST API follows. Specs live in `contracts/openapi/<service>/v1.yaml` (OpenAPI 3.1). Clients call services through the gateway; services call each other directly with service authentication.

## URLs and versions (decided: versioned; format proposed)

- Base: `https://api.<domain>/v1/<resource>`; the gateway routes by resource to the owning service.
- Version in the path: `/v1/loans`. A new version only for a breaking change.
- Resources are plural nouns in kebab-case: `/v1/membership-plans`, `/v1/classes/{id}/assignments`.
- Actions that aren't plain create, read, update or delete use a sub-resource: `POST /v1/loans/{id}/renewals`.
- The signed-in person's own data: `/v1/me/...` (`/v1/me/loans`, `/v1/me/school`).

## Methods and status codes

| Use | Method | Success |
| --- | --- | --- |
| Read one or many | GET | 200 |
| Create | POST | 201 with `Location` |
| Replace | PUT | 200 |
| Change some fields | PATCH (JSON Merge Patch) | 200 |
| Remove or cancel | DELETE | 204 |
| Accepted for background work | POST | 202 with a status URL |

| Error | Code |
| --- | --- |
| Invalid input | 400 |
| Not signed in | 401 |
| Not allowed | 403 |
| Not found, or not visible to you | 404 |
| Conflict (state or version) | 409 |
| Precondition failed (`If-Match` mismatch) | 412 |
| Business rule refused | 422 |
| Rate limited | 429 with `Retry-After` |
| Server or dependency failure | 500, 502, 503, 504 |

## Errors (proposed): RFC 9457 problem details

```json
{
  "type": "https://docs.<domain>/errors/loan-limit-reached",
  "title": "Loan limit reached",
  "status": 422,
  "detail": "This member already has 5 books on loan.",
  "instance": "/v1/loans",
  "code": "LOAN_LIMIT_REACHED",
  "traceId": "4bf92f3577b34da6a3ce929d0e0e4736"
}
```

- `code` is stable and machine-readable; clients map it to translated text.
- Never put personal data or internal details in errors.

## Pagination, filtering, sorting

- Cursor pagination: `?limit=50&cursor=…`; responses include `next_cursor` (null at the end). Maximum `limit` is 200.
- Filters as query parameters: `?status=active&branch_id=…`.
- Sorting: `?sort=-created_at,title`.

## Idempotency

- `Idempotency-Key` header (a UUID) is **required** on payment, order, refund, loan and return requests, and accepted on all POSTs.
- The server stores the key with the response for 24 hours and returns the same response on repeat.

## Concurrency

- Rows people edit return an `ETag`; updates send `If-Match`. A mismatch returns 412.

## JSON style

- Field names in `snake_case`.
- Times in RFC 3339 UTC: `2027-03-14T09:30:00Z`.
- Money: `{"amount_minor": 110000, "currency": "NGN"}`. Never a decimal number.
- IDs are strings (UUIDv7).
- Absent and `null` mean different things in PATCH: absent leaves a field alone, `null` clears it.

## Authentication

- Clients send `Authorization: Bearer <access token>` (10-minute JWT from `auth`).
- The gateway validates the token and forwards verified claims; each service validates again (signature, audience, expiry) and checks role and ownership.
- Service-to-service calls use mutual TLS inside the cluster plus a service token with its own audience.
- Public read-only endpoints (search, book, author and library pages) need no token and are cached.

## Rate limits

Per account and per tenant at the gateway. Responses include `RateLimit-Limit`, `RateLimit-Remaining` and `RateLimit-Reset`. Defaults (proposed): 600 requests a minute per account; desk endpoints 1,200; imports and exports limited per tenant.

## Deprecation (proposed)

- An old version keeps working for at least 6 months after the new one ships.
- Responses on a deprecated version carry `Deprecation` and `Sunset` headers, and a `Link` to the migration note.
- The gateway logs who still calls deprecated versions.

## Public API and webhooks (B4)

- Library API keys from `integrations`, scoped by permission and tenant, sent as `Authorization: Bearer <key>`.
- Webhooks are signed with HMAC-SHA256 over the timestamp and body (`Bibliotheca-Signature` header), retried with backoff for 24 hours, and logged.
- The public API is a documented subset of `/v1`, generated from the same OpenAPI specs.

## Example: lend a copy at the desk

```http
POST /v1/loans
Authorization: Bearer eyJ…
Idempotency-Key: 0193b0a2-7c1e-7d2a-9f10-5c3e8a1b2c4d
Content-Type: application/json

{"card_token": "mc_…", "copy_barcode": "LIB-000123", "branch_id": "0193b…"}
```

```http
HTTP/1.1 201 Created
Location: /v1/loans/0193b0a3-…

{"id": "0193b0a3-…", "copy_id": "…", "due_at": "2027-03-28T23:59:59Z", "renewals_left": 2}
```

docs/EVENTS_AND_JOBS.md

# Events and jobs

Kafka carries **events** (facts that happened, many listeners). RabbitMQ carries **jobs** (one unit of work, one worker). Both are versioned (decided) and defined in Protobuf in `contracts/proto/` (proposed).

## Naming (proposed)

- Events: `service.thing.happened.v1`, such as `borrow.loan.started.v1`. One Kafka topic per event name.
- Jobs: `service.work.requested.v1`, such as `files.scan.requested.v1`. One RabbitMQ queue per job name, plus `.retry` and `.dlq` queues.
- Protobuf packages carry the version: `bibliotheca.borrow.v1`.

## Rules (proposed)

1. **IDs, not personal data.** Events carry IDs and the minimum facts. Listeners fetch details by API if they need them.
2. **Envelope on every message:** `event_id` (UUIDv7), `occurred_at`, `producer`, `tenant_id` (if any), `traceparent`.
3. **Outbox:** written in the same transaction as the change; a relay publishes and marks it sent.
4. **Idempotent consumers:** record `event_id` in `processed_events`; skip repeats.
5. **Ordering:** Kafka key = the aggregate ID (`loan_id`, `order_id`), so one aggregate's events stay in order.
6. **Breaking changes:** publish `.v2` alongside `.v1` until every listener moves; never reuse a field number; removed fields become `reserved`.
7. **CI:** `buf lint` and `buf breaking` on every change to `contracts/`.
8. **Retention:** Kafka keeps events 7 days (longer for topics analytics replays: 30 days).

## Envelope

```proto
syntax = "proto3";
package bibliotheca.common.v1;

message Envelope {
  string event_id = 1;      // UUIDv7
  string occurred_at = 2;   // RFC 3339 UTC
  string producer = 3;      // service name
  optional string tenant_id = 4;
  string traceparent = 5;   // W3C trace context
}
```

## Release 1 events

| Event | Producer | Payload (IDs and facts) | Main listeners |
| --- | --- | --- | --- |
| `auth.account.registered.v1` | auth | account_id | users, notification |
| `users.account.suspended.v1` | users | account_id | auth, every service holding personal data |
| `users.account.deleted.v1` | users | account_id | every service holding personal data |
| `users.family.changed.v1` | users | family_id, account_ids | borrow, classroom, notification |
| `users.role.granted.v1` / `revoked.v1` | users | account_id, tenant_id, role | auth, audit |
| `library.application.decided.v1` | library | tenant_id, decision | notification, search, audit |
| `library.plan.changed.v1` / `lapsed.v1` | library | tenant_id, plan, status | borrow, store, membership, notification |
| `membership.started.v1` / `ended.v1` | membership | membership_id, tenant_id, account_id | borrow, analytics, notification |
| `membership.active-count.changed.v1` | membership | tenant_id, count | library |
| `books.book.published.v1` / `withdrawn.v1` / `hidden.v1` | books | book_id, tenant_id | search, store, borrow |
| `authors.identity.verified.v1` / `failed.v1` | authors | author_id | books, notification |
| `borrow.loan.started.v1` | borrow | loan_id, tenant_id, account_id, copy_id, due_at | notification, analytics |
| `borrow.book.returned.v1` | borrow | loan_id, copy_id | search, analytics |
| `borrow.hold.ready.v1` | borrow | reservation_id, collect_by | notification |
| `borrow.queue.turn.v1` | borrow | licence_id, account_id | notification |
| `borrow.copy.availability-changed.v1` | borrow | book_id, tenant_id, branch_id, available | search |
| `reading.daily.completed.v1` | reading | account_id, day, minutes | analytics, classroom, awards (B3) |
| `reading.book.finished.v1` | reading | account_id, book_format_id | classroom, analytics |
| `store.order.completed.v1` | store | order_id, seller_tenant_id, lines | borrow, inventory, analytics, classroom |
| `store.order.refunded.v1` | store | order_id | borrow, ledger, analytics |
| `payments.payment.succeeded.v1` / `failed.v1` / `refunded.v1` | payments | payment_id, checkout_id, amount | store, membership, library, ledger, invoice |
| `payments.payout.sent.v1` / `failed.v1` | payments | payout_id, tenant_id | notification, ledger |
| `invoice.issued.v1` | invoice | invoice_id, file_id | notification |
| `classroom.enrolment.activated.v1` / `ended.v1` | classroom | enrolment_id, tenant_id, account_id, class_id | borrow, notification |
| `classroom.assignment.created.v1` | classroom | assignment_id, class_id, due_at | notification |
| `classroom.student.graduated.v1` / `transferred.v1` | classroom | account_id, tenant_id | borrow, notification, analytics |
| `support.report.created.v1` | support | report_id, content_ref | notification |
| `support.content.actioned.v1` | support | content_ref, action | books, classroom, chat (B2) |
| `files.file.ready.v1` / `blocked.v1` | files | file_id, owner_service | owner service |

## Release 1 jobs

| Job | Producer | Worker | Notes |
| --- | --- | --- | --- |
| `files.scan.requested.v1` | files | Rust files worker | Virus scan, type and size checks |
| `files.epub.inspect.requested.v1` | files | Rust files worker | Read EPUB or PDF metadata |
| `files.lcp.protect.requested.v1` | files | Rust files worker | Encrypt with LCP |
| `books.import.requested.v1` | books | Rust import worker | CSV and MARC imports, row report |
| `classroom.import.requested.v1` | classroom | classroom worker | Classes and students |
| `search.index.requested.v1` | search | Rust search worker | Batch indexing |
| `email.send.requested.v1` | notification | email | Separate urgent and bulk queues |
| `push.send.requested.v1` | notification | notification worker | FCM and APNs |
| `inventory.hold.expire.requested.v1` | scheduler | inventory | Release stock after 15 minutes |
| `payments.payout.run.requested.v1` | scheduler | payments | Weekly payouts |
| `users.erasure.requested.v1` | users | each service's erasure worker | After the 30-day wait |

## Failure handling

- Retries with growing delays: 30 s, 2 min, 10 min, 1 h, 6 h.
- Then the dead-letter queue, which alerts the owning team with the job ID and error.
- Workers are idempotent: a repeat job does nothing new.

docs/SECURITY_AND_PRIVACY.md

# Security and privacy

How Bibliotheca protects accounts, data, money and children. Labels: **D** decided, **P** proposed. Compliance with a specific law depends on the launch country (open question 1); this doc is written so that country rules plug in.

## Authentication (`auth`)

| Rule | Label |
| --- | --- |
| Passwords hashed with Argon2id; minimum 10 characters; checked against known breached passwords | P |
| Two-step sign-in required for library staff, authors, school admins, teachers and platform staff; optional for readers | D (schools P) |
| TOTP authenticator apps with backup codes in R1; passkeys later | P |
| Access tokens: JWT, 10 minutes, signed with keys rotated every 90 days (JWKS endpoint) | P |
| Refresh tokens: opaque, rotate on every use; reuse of an old one revokes the whole session family | P |
| Sign-in throttling per account and per IP; lockout notices by email | P |
| Pupil sign-in: school code plus a signed QR token or picture password; session bound to one device; revocable by the school | D (mechanics P) |
| Staff admin: separate domain, two-step sign-in, IP allowlist or VPN, shorter sessions (8 hours) | D (details P) |

## Authorisation

- **Deny by default** in every service; the gateway check is never the only one (P).
- Role-based access per tenant (roles in [DATA_MODEL.md](#doc-data-model), `role_grants`), plus ownership checks on every resource ("is this loan yours, or in your tenant?").
- PostgreSQL row-level security on `tenant_id` as a second line of defence (P).
- Staff tokens are scoped to one tenant at a time; switching tenants issues a new token (P).
- Platform staff access by team (verification, moderation, support, finance, growth, system admins) (P).
- Support access to a tenant's data needs approval, lasts a set time, and is logged (P).

## Who sees what (summary)

| Data | Who can see it |
| --- | --- |
| A reader's notes | Only the reader. Never parents, librarians, teachers or staff |
| Reading progress | The reader; parents of children; librarians for their own library's books (readers are told); teachers for books they assigned |
| Purchases | The reader, the seller (order details, not reading), finance staff |
| Which reader bought or read a book | Never the author: authors see totals only (D) |
| Private messages (B2) | The people in the conversation; moderators only when reported (P) |
| Identity documents | Verification staff only; we store the provider's result, not the ID images (P) |
| Library registration documents | Verification staff only; encrypted, malware-scanned (P) |

Full matrix: design doc, Permissions and privacy tab.

## Children and students

| Rule | Label |
| --- | --- |
| Children's accounts are linked to a parent; the parent gives consent | D |
| The age a child's account becomes their own follows their country's law | D |
| Children see only age-appropriate books; no marketing; not in public rankings; never fined | P |
| Children can't message or call adults outside their family (B2) | P |
| Primary pupils' accounts are created by the school from its class list, then linked to a parent | D |
| The school manages the school membership; the account and notes stay with the person (for a child, the parent) | D |
| University parent access is off by default; the school can turn it on; the student must agree | D (agreement P) |
| Teachers see progress only on books they assigned | P |

When a school creates children's accounts, the school may become responsible for consent under local law (for example the Nigeria Data Protection Act 2023, or COPPA and FERPA in the United States). The school agreement must say who is the data controller, and a legal review is a release 1 gate.

## Content protection

| Rule | Label |
| --- | --- |
| Authors choose copy protection; protected books open on up to 5 devices per reader | D |
| Protected books on apps use Readium LCP (production needs an EDRLab certificate) | D (certificate open) |
| No app can print a book or material | D |
| Android: screenshots blocked on protected content (secure window flag) | P |
| iOS and web: screenshots can't be fully blocked; protected school material carries a light watermark with the reader's name | P |
| Downloads are short-lived signed links (5 minutes), issued only after the owning service approves | P |
| Teachers confirm the right to share uploads; takedown through `support` | P |

## Data protection

- TLS 1.2+ for all traffic; HSTS on web domains; mutual TLS between services inside the cluster.
- Encryption at rest for databases, object storage and backups; field-level encryption for MFA secrets and bank details.
- Secrets in a secrets manager; never in Git, images or logs.
- No personal data in logs, traces, metric labels, events or error reports; IDs only.
- Account deletion: 30-day wait, then each service's erasure worker removes personal data; financial records kept without the profile (D).
- Data export on request (P).
- Data residency: set with the launch country.

## Uploads

- Pre-signed uploads to a quarantine bucket; virus scan, type sniffing (not file extension), size limits, EPUB and PDF checks; only then moved to the main bucket.
- Images re-encoded to strip metadata.
- Documents are never rendered from user HTML; EPUB content runs in a sandboxed reader.

## Payments

- Card data never touches our systems; the provider's hosted pages or fields collect it.
- Provider webhooks verified by signature and replay window; processed idempotently.
- Two-person approval for large refunds (P); payouts only to verified bank accounts.

## Audit (`audit`)

Append-only records of: sign-ins to staff accounts, role changes, approvals and rejections, refunds, payouts, support access to tenant data, content takedowns, transfers and graduations, data exports and deletions. Each record: who, what, which tenant, when, why, trace ID. Kept 7 years.

## Threat model (top risks)

| Threat | Example | Main controls |
| --- | --- | --- |
| Cross-tenant data leak | A librarian reads another library's members | Token tenant scope, service checks, row-level security, tests per endpoint |
| Insecure direct object reference | Changing an ID in a URL to see someone's loan | Ownership checks in every handler; 404 for not-yours |
| Account takeover | Credential stuffing on reader accounts | Breached-password check, throttling, optional two-step sign-in, new-device alerts |
| Child safety | An adult contacting a pupil | No adult–child messages outside family, reporting, moderation |
| Content piracy | Bulk downloading protected books | LCP, device limits, short-lived links, rate limits, watermarking |
| Payment fraud | Stolen cards buying e-books to resell | Provider fraud tools, refund rules, velocity limits |
| Malicious uploads | Malware in a teacher's document | Quarantine, scanning, sandboxed rendering |
| Insider misuse | Staff browsing reader data | Team-scoped access, approval for tenant access, audit log |
| Supply chain | A compromised npm or Maven package | Lockfiles, pinned versions, dependency scanning, signed images |

## Security testing

- Static analysis and dependency scanning on every pull request.
- Dynamic scanning of staging weekly.
- A penetration test before release 1 and yearly after.
- Security review required for changes to `auth`, `payments`, `ledger`, `audit`, `classroom` and children's features.

docs/CLIENTS.md

# Clients

The five apps and how each is built. Decided: one Bibliotheca app per platform for all four account types; a separate marketing website; a separate internal staff admin; JavaScript only (no TypeScript); Kotlin on mobile; Rust and Tauri on desktop.

## Overview

| App | Folder | Stack | Rendering |
| --- | --- | --- | --- |
| Marketing website | `clients/marketing` | Next.js, JavaScript | Server-rendered and static pages, for search engines |
| Bibliotheca web app | `clients/web` | Next.js, JavaScript | Client-rendered behind sign-in (proposed), so it can be bundled into the desktop app |
| Bibliotheca desktop app | `clients/desktop` | Rust, Tauri 2 | Bundles the web app's static build |
| Bibliotheca mobile app | `clients/mobile` | Kotlin, Compose Multiplatform (Android, iOS) | Native |
| Staff admin | `clients/admin` | Next.js, JavaScript | Server-rendered behind sign-in, internal domain |

Compose Multiplatform for iOS has been stable since version 1.8.0 (May 2025), so one Kotlin UI codebase can serve Android and iOS.

## Account types inside one app (decided)

- After sign-in, the person lands in their last-used account type; the **account switcher** lists every role they hold.
- Each account type is a **feature module** with its own navigation, home and screens: `reader`, `author`, `library`, `school` (with sub-areas for admin, school library, teacher, student, parent).
- Modules share the design system, API client, auth, offline storage and the reader engine.
- A module loads only when used (code splitting on web; lazy navigation graphs on mobile), so readers don't download the library desk.

```
clients/web/src/
  app/                 routes (Next.js App Router), thin
  features/
    reader/  author/  library/  school/  shared/
  design-system/       generated tokens and components
  lib/                 api client, auth, i18n, offline, telemetry
```

## Web app (`clients/web`)

| Concern | Approach (proposed) |
| --- | --- |
| Language | JavaScript (ES2023), JSDoc comments for documenting shapes |
| Server data | TanStack Query with the generated API client from OpenAPI specs |
| Forms | Controlled forms with schema validation shared with the API spec |
| Routing | App Router; each account type under its own route group |
| Offline | Service worker; IndexedDB for downloaded books, notes and progress queue |
| Reader | Readium web toolkit (a third-party library may be written in TypeScript; our code stays JavaScript) |
| Internationalisation | Message catalogues per locale; no hard-coded strings |
| Accessibility | Headless accessible primitives; automated checks in CI; keyboard paths for the desk |
| Telemetry | OpenTelemetry web SDK for key journeys; no personal data |

The desk screen is built for keyboard-wedge USB scanners: one focused input, scans end with Enter, nothing steals focus.

## Desktop app (`clients/desktop`)

- Tauri 2 shell around the web app's static build, so desktop reuses the web designs (decided).
- Native extras: title bar and menu, auto-update with signed installers, deep links, file access for imports and exports, offline storage, a scanner-ready indicator.
- Copy protection on desktop uses the same approach as the web reader unless a Readium LCP desktop module is licensed.

## Mobile app (`clients/mobile`)

| Concern | Approach (proposed) |
| --- | --- |
| UI | Compose Multiplatform, shared for Android and iOS; platform look where it matters (back gestures, share sheets, pickers) |
| Networking | Ktor client generated from OpenAPI specs |
| Local database | SQLDelight or Room (multiplatform) for downloads, notes, progress and the notification inbox |
| Reader | Readium Kotlin toolkit on Android and Readium Swift toolkit on iOS, wrapped behind one shared interface |
| Copy protection | Readium LCP production module (after EDRLab certification) |
| Screenshots | Blocked on protected screens on Android with the secure window flag; iOS can't block them fully |
| Camera scanning | Platform barcode scanners wrapped behind one interface |
| Push | FCM (Android), APNs (iOS) |
| Purchases | Hand off to the website until in-app purchase is decided |
| Low-data mode | Covers off, text only, downloads on Wi-Fi only |

## Marketing website (`clients/marketing`)

- Server-rendered public pages (book, author, library) with structured data (`schema.org` Book, Person, Library) and sitemaps for search and answer engines.
- Checkout and membership payment pages used by the mobile hand-off.
- Calls only public, cached API endpoints, plus checkout endpoints.

## Staff admin (`clients/admin`)

- Separate domain and admin gateway; two-step sign-in; IP allowlist or VPN.
- Dense tables with filters, keyboard shortcuts for queues, documents shown beside decision buttons.
- Every action calls services that record to `audit`.

## Shared rules for every client

- Every screen has loading, empty, error and offline states (design doc).
- Every status shows a word and an icon, never colour alone.
- Prices come from the API already including the service fee; clients never calculate fees.
- Text from translation files; layouts tolerate 40% longer text.
- No personal data in client logs or crash reports.

docs/DESIGN_SYSTEM.md

# Design system (for developers)

How the designer's design system becomes code on web, desktop and mobile. The visual design itself comes from the designer in Figma; this doc covers tokens, components, theming and accessibility in code.

## Source of truth

1. The designer defines tokens as **Figma variables** with modes: light, dark, and sepia for the reading page.
2. Tokens are exported as JSON in the W3C Design Tokens format to `design/tokens/` in the repo.
3. A build step (Style Dictionary, proposed) generates:

| Target | Output |
| --- | --- |
| Web and desktop | CSS custom properties per theme, plus a JavaScript object |
| Mobile | Kotlin objects for colours, type, spacing, shapes |
| Staff admin, marketing | The same CSS custom properties |

4. Nobody types a hex value or pixel size in app code. Lint rules flag raw values.

## Token names (decided: by role, not by colour)

| Group | Examples |
| --- | --- |
| Surface | `surface`, `surface-raised`, `surface-glass`, `surface-glass-solid` |
| Text | `text`, `text-muted`, `text-on-accent`, `text-link` |
| Accent | `accent`, `accent-hover`, `accent-pressed` |
| Border | `border`, `border-strong`, `focus-ring` |
| Status | `status-positive`, `status-warning`, `status-negative`, `status-progress`, `status-neutral` (each with `-bg`, `-text`, `-icon`) |
| Reading | `reading-page-light`, `reading-page-sepia`, `reading-page-dark`, `reading-text-*` |
| Type | `font-body`, `font-display`, `font-dyslexia`, `size-100` … `size-900`, `line-height-*` |
| Space | `space-1` … `space-12` (4 px base, proposed) |
| Radius, shadow, blur, motion | `radius-*`, `shadow-*`, `blur-glass`, `duration-*`, `easing-*` |

## Themes and settings

| Setting | Web | Mobile |
| --- | --- | --- |
| Light and dark | `data-theme` attribute on `<html>`, defaulting to the system setting | Follows the system setting; in-app override |
| Sepia (reading only) | Reading container theme | Reading screen theme |
| Reduce transparency | Swap `surface-glass` for `surface-glass-solid` when the system asks (where browsers support the media query) and when the in-app setting is on | System accessibility setting plus in-app setting |
| Reduce motion | `prefers-reduced-motion`: no parallax, short fades only | System setting |
| Text size | rem-based type; works at 200% | Respects system font scale |
| Dyslexia-friendly font | Swaps `font-body` in the reader | Same |
| Low-end devices | Glass and blur off automatically when performance is poor | Same |

Glass rule: text on glass must meet contrast (4.5:1, or 3:1 for large text and controls) against the **worst case** background behind it; otherwise use the solid surface.

## Components

The designer delivers each component with variants and states. Code mirrors the names exactly.

| Component | Notes for code |
| --- | --- |
| Button | Variants: primary, secondary, quiet, danger; sizes; loading and disabled states; minimum 44 × 44 px target on mobile |
| Field | Label always visible; hint; error text linked with `aria-describedby`; required marker in words |
| Select, combobox, date picker | Keyboard and screen reader complete |
| Table | Sortable headers, sticky header, row selection, dense mode for library and staff |
| List and card | Book card with cover, title, author, format and availability |
| Tabs, menus, dialogs, drawers | Focus trapped in dialogs; Escape closes; focus returns |
| Notification and toast | Polite live region; never the only place an error appears |
| Status label | Word plus icon from the status tones; never colour alone |
| Progress | Bar and ring; labelled with the percentage in text |
| Price | Always the full amount; optional "Includes N service fee" line; currency formatted by locale |
| Scan field | Always focused on the desk; announces each scan result |
| Book cover | Fixed aspect ratio, blurred placeholder, alt text from the title |
| Empty, error, offline states | Standard layouts with a next step and retry |
| Account switcher | Lists roles grouped by account type |

## Accessibility in code (decided: WCAG 2.2 AA)

- Semantic HTML first; ARIA only where HTML has no element.
- Visible focus on every control (`focus-ring` token), never hidden behind sticky bars.
- Every image has alt text or is marked decorative.
- Every drag action has a tap or keyboard alternative.
- Sign-in codes can be pasted.
- Automated checks (axe) in CI on web; Compose accessibility checks in mobile tests; manual screen-reader passes before release.

## Icons

One icon set from the designer, exported as SVG; generated into an icon component on web and vector drawables or image vectors on mobile. Icons that carry meaning have labels.

## Versioning

The token and component packages are versioned together. A breaking change to a token name is a major version and needs a migration note.

docs/SEO_AEO.md

# SEO and AEO

How people find Bibliotheca through search engines (SEO) and AI answer engines (AEO). Discoverability through SEO and AEO is decided; the details are proposed.

## What gets found

| Page | URL pattern (proposed) | Why it matters |
| --- | --- | --- |
| Book | `/books/<slug>-<id>` | People search for titles and authors |
| Author | `/authors/<slug>-<id>` | Authors share their page |
| Library | `/libraries/<slug>-<id>` | "Library near me" searches |
| School (public profile, if the school opts in) | `/schools/<slug>-<id>` | Parents and students |
| Subject and city listings | `/subjects/<slug>`, `/libraries/in/<city>` | Long-tail searches |
| Help articles | `/help/<slug>` | Answers to common questions |

Signed-in app pages are never indexed.

## Technical rules

- Server-rendered HTML for every public page, readable without JavaScript.
- One canonical URL per page; `rel="canonical"` on variants.
- Structured data (JSON-LD, schema.org): `Book` with `workExample` per format and ISBN, `Person` for authors, `Library` with address and opening hours, `Organization` for the company, `FAQPage` on help pages where it fits, `BreadcrumbList`.
- XML sitemaps split by type, updated from events (`books.book.published.v1`, `library.application.decided.v1`).
- `robots.txt` allows public pages and blocks app, admin and API hosts.
- Core Web Vitals in the "good" range on public pages.
- `hreflang` once more than one language ships.
- Open Graph and social cards for books, authors and libraries.

## AEO (answer engines)

- Clear, factual first paragraphs: what the book is, who wrote it, where to borrow or buy it, in plain sentences.
- Consistent facts across pages (title, author, availability) so engines can trust them.
- Help articles written as direct answers to real questions ("How do I join a library on Bibliotheca?").
- An `llms.txt` file listing the most useful public pages (an emerging convention; low cost).
- No content hidden behind scripts or tabs on public pages.

## Content

- Every public book page needs a real description; authors are prompted for one when publishing.
- Library pages show branches, hours, plans and digital collections.
- Avoid thin duplicate pages: one page per book (grouped by ISBN), listing which libraries have it.

## Measuring

- Search console data per domain, monthly review.
- Track sign-ups and library joins that started on a public page.

docs/PROJECT_STRUCTURE.md

# Project structure

A written map of the monorepo. Top-level folders are decided; the client folders follow the 2026-12-14 decision (one app per platform); deeper layout is proposed. The owner scaffolds; this is the target.

```
bibliotheca/
├── README.md
├── CLAUDE.md
├── CONTRIBUTING.md
├── SECURITY.md
├── CHANGELOG.md
├── .claude/                     settings and skills for Claude
├── .github/
│   ├── workflows/               one workflow per service and client, path-filtered
│   ├── CODEOWNERS
│   └── pull_request_template.md
├── clients/
│   ├── marketing/               Next.js marketing website (JavaScript)
│   ├── web/                     Next.js Bibliotheca web app (JavaScript)
│   ├── desktop/                 Tauri 2 shell (Rust) bundling clients/web
│   ├── mobile/                  Compose Multiplatform (Kotlin): androidApp, iosApp, shared
│   ├── admin/                   Next.js staff admin (JavaScript)
│   └── shared/                  shared JavaScript packages: api client, i18n, design-system output
├── design/
│   └── tokens/                  design tokens exported from Figma (JSON)
├── services/
│   ├── gateway/                 Envoy configuration
│   ├── auth/                    Java, Spring Boot
│   ├── users/
│   ├── library/
│   ├── membership/
│   ├── books/
│   ├── authors/
│   ├── borrow/
│   ├── files/                   Java API + workers/ (Rust)
│   ├── reading/
│   ├── notes/
│   ├── search/                  Rust (Tantivy)
│   ├── store/
│   ├── inventory/
│   ├── payments/
│   ├── invoice/
│   ├── ledger/
│   ├── notification/
│   ├── email/
│   ├── support/
│   ├── audit/
│   ├── classroom/
│   ├── analytics/
│   ├── chat/  room/  awards/  marketing/  integrations/
│   ├── media/                   audio/ and video/ (Java API, Rust workers)
│   ├── video/  voice/
│   ├── recommendations/         Python
│   └── translations/            Python
├── contracts/
│   ├── openapi/<service>/v1.yaml
│   ├── proto/bibliotheca/<service>/v1/*.proto
│   └── buf.yaml
├── deploy/                      Helm charts, values per environment, Argo CD apps
├── infra/                       OpenTofu or Terraform: clusters, networks, DNS, buckets
├── scripts/                     Go: dev tools, seed data, codegen helpers
└── docs/                        this documentation
```

## Inside a Java service (proposed)

```
services/borrow/
├── README.md                    what it owns, how to run, its events
├── PERSONAL_DATA.md             personal fields and how erasure works
├── Makefile                     dev, test, lint, build
├── Dockerfile
├── .env.example
├── build.gradle.kts             or pom.xml
├── src/main/java/org/bibliotheca/borrow/
│   ├── api/                     REST controllers, request and response mapping
│   ├── domain/                  entities, rules, no framework code
│   ├── application/             use cases (lend, return, renew, grant access)
│   ├── infrastructure/          database, Kafka, RabbitMQ, HTTP clients
│   └── config/
├── src/main/resources/db/migration/   Flyway migrations
└── src/test/java/…              unit, integration (Testcontainers), contract tests
```

Rust engines live inside the service that owns them (`services/files/workers/`, `services/search/`) (proposed answer to the open question).

## Inside a client module

```
clients/web/src/features/library/
├── desk/                        screens, hooks, tests for lend and return
├── catalogue/
├── members/
├── money/
└── manage/
```

## Rules

- A service never imports another service's code. Shared code is only in generated contract clients.
- `clients/shared/` holds only code every JavaScript client needs; account-type code stays in its feature module.
- Generated code (API clients, Protobuf classes, tokens) goes in `generated/` folders and is never edited by hand.

docs/CODING_STANDARDS.md

# Coding standards

Shared rules first, then per language. Formatters and linters enforce what they can; reviewers check the rest.

## Everyone

- Names say what things are: `activeLoanCount`, not `cnt`. No `utils`, `helpers` or `common` dumping grounds.
- Functions do one thing. Guard clauses instead of deep nesting.
- Errors are handled where something can be done about them; otherwise they propagate with context.
- No personal data in logs. Log IDs.
- Money uses the shared money library; never floats.
- Time is UTC in storage and APIs; convert only for display.
- No commented-out code. Comments explain *why*, not *what*.
- Every public function, endpoint and event is documented.

## Java (services)

| Topic | Rule |
| --- | --- |
| Version | Java 21 or later (virtual threads where useful) |
| Framework | Spring Boot; Spring Web for REST; Spring Data JDBC or JPA per service, consistently |
| Layout | `api`, `application`, `domain`, `infrastructure`, `config` (see PROJECT_STRUCTURE.md) |
| Domain | Plain Java; no Spring annotations in `domain` |
| Immutability | Records for values and DTOs |
| Nulls | `Optional` for return values that may be empty; never for fields or parameters |
| Errors | Domain exceptions mapped to RFC 9457 problem details in one place |
| Format and lint | Spotless (google-java-format), Error Prone, Checkstyle |
| Tests | JUnit 5, AssertJ, Testcontainers |

## JavaScript (web, marketing, admin)

| Topic | Rule |
| --- | --- |
| Language | JavaScript only, ES modules; **no TypeScript files** (decided) |
| Types | JSDoc on exported functions and components to document shapes |
| Framework | Next.js App Router; React function components and hooks |
| Data | TanStack Query for server state; no global store unless needed |
| Styling | Design tokens through CSS custom properties; no raw colours or sizes |
| Format and lint | Prettier, ESLint (including jsx-a11y and React hooks rules) |
| Tests | Vitest and Testing Library; Playwright for end-to-end |

## Kotlin (mobile)

| Topic | Rule |
| --- | --- |
| UI | Compose Multiplatform; stateless composables with state hoisted to view models |
| Architecture | Unidirectional data flow: UI → view model → use case → repository |
| Concurrency | Coroutines and Flow; no blocking calls on the main thread |
| Format and lint | ktlint, detekt |
| Tests | kotlin.test, Turbine for flows, Compose UI tests |

## Rust (workers, search, desktop)

| Topic | Rule |
| --- | --- |
| Edition | Latest stable edition |
| Errors | `thiserror` for libraries, `anyhow` at binaries' edges |
| Async | Tokio |
| Safety | No `unsafe` without a comment and a reviewer from the owning team |
| Format and lint | rustfmt, clippy with warnings as errors |
| Tests | Unit tests beside code; integration tests in `tests/` |

## Python (recommendations, translations)

| Topic | Rule |
| --- | --- |
| Version | Latest supported Python 3 |
| Typing | Type hints everywhere; checked with a type checker in CI |
| Format and lint | Ruff (format and lint) |
| Packaging | One `pyproject.toml` per service, locked dependencies |
| Tests | pytest |

## Go (scripts)

| Topic | Rule |
| --- | --- |
| Use | Developer and operations scripts in `scripts/` only |
| Format and lint | gofmt, go vet, golangci-lint |
| Errors | Wrap with `%w`; no panics in normal flow |

## Contracts

- OpenAPI 3.1 for REST; field names `snake_case`.
- Protobuf for events and jobs; `buf lint` and `buf breaking` must pass.
- Changing a contract is its own pull request, merged before the code that uses it.

docs/TESTING.md

# Testing strategy

Test the rules that matter most where they are cheapest to test, and prove the main journeys end to end. Proposed throughout.

## Layers

| Layer | What it proves | Tools | Runs |
| --- | --- | --- | --- |
| Unit | Domain rules: fees, due dates, licence checks, graduation | JUnit, Vitest, kotlin.test, cargo test, pytest | Every commit |
| Integration | A service with its real database, Kafka and RabbitMQ | Testcontainers | Every pull request |
| Contract | A service matches its OpenAPI spec; consumers match providers; Protobuf compatible | OpenAPI validation, consumer-driven contract tests, `buf breaking` | Every pull request |
| Component (UI) | Screens render each state, are accessible | Testing Library, Compose UI tests, axe | Every pull request |
| End to end | Main journeys across services and clients | Playwright (web), Maestro or platform UI tests (mobile) | On merge to main, in staging |
| Load | Targets in REQUIREMENTS_NON_FUNCTIONAL.md | k6 | Before each release |
| Security | Known vulnerabilities, injection, access control | Static analysis, dependency scans, dynamic scans, penetration test | CI, weekly, yearly |
| Accessibility | WCAG 2.2 AA | axe in CI, manual screen-reader passes | Every pull request, each release |
| Recovery | Backups restore within the RTO | Restore drill | Monthly |

## Must-have tests

### Tenancy and access

- For every endpoint: a person from tenant A gets 404 for tenant B's resources.
- Row-level security on: a query without `app.tenant_id` set returns nothing.
- A teacher can't see progress on books they didn't assign; a parent can't see notes; an author can't see buyers.

### Money

- The fee test vectors in PAYMENTS_AND_LEDGER.md pass in every language that prices.
- Every ledger transaction sums to zero.
- Replaying a payment webhook changes nothing.
- A refund reverses access, the order and the ledger.

### Lending

- Two desks lending the same copy at once: one succeeds, one gets a conflict.
- Renewal refused when someone is waiting.
- A ready reservation expires after the collection window and passes to the next person.

### Schools

- Import with bad rows reports each error and imports the good rows.
- Graduation removes class licence access and keeps notes and the attendance record.
- University parent access stays off until both the school and the student allow it.
- A pupil's QR card stops working once revoked.

### Accounts

- Deletion waits 30 days, can be cancelled, then erases personal data in every service.
- A role needing two-step sign-in can't be used until it is set up.

## Test data

- Generated data only; never copies of production personal data.
- Shared seed scripts (Go, in `scripts/`) create a library, a school with classes, an author with books, and readers with each role.

## Coverage

- Business logic: at least 80% line coverage, and every rule in REQUIREMENTS_FUNCTIONAL.md that has an acceptance line has a test.
- Coverage is a floor, not a goal; mutation testing on `ledger`, `store` and `borrow` rules.

## Definition of done for a feature

- \[ \] Unit and integration tests for its rules
- \[ \] Contract tests for any API or event it adds
- \[ \] UI tests for each state of its screens
- \[ \] End-to-end test if it is part of a main journey
- \[ \] Accessibility check passed
- \[ \] Dashboards and alerts updated

docs/GIT_WORKFLOW.md

# Git workflow

Trunk-based development on one monorepo. Proposed.

## Branches

- `main` is always deployable and protected: no direct pushes, CI must pass, at least one approval.
- Short-lived branches from `main`, merged within a few days:

| Prefix | Use | Example |
| --- | --- | --- |
| `feat/` | New behaviour | `feat/borrow-renewals` |
| `fix/` | Bug fix | `fix/store-fee-rounding` |
| `docs/` | Documentation | `docs/api-errors` |
| `chore/` | Tooling, dependencies | `chore/upgrade-spring` |
| `contract/` | Contract-only change | `contract/borrow-v1-renewal-field` |

## Commits: Conventional Commits

```
<type>(<scope>): <summary in the imperative, under 72 characters>

<why the change was needed, if not obvious>

Refs: #123
```

- Types: `feat`, `fix`, `docs`, `refactor`, `test`, `chore`, `perf`, `build`, `ci`.
- Scope: the service or client folder name (`borrow`, `web`, `contracts`).
- A breaking contract change adds `!` and a `BREAKING CHANGE:` footer.

## Pull requests

- Squash merge; the pull request title becomes the commit message, so it follows the format above.
- Use the checklist in CONTRIBUTING.md.
- `CODEOWNERS` routes reviews to the owners of each service.

## Tags and versions

- Services deploy from commits; no service version numbers.
- Contracts carry versions in their names (`v1`, `v2`).
- Desktop and mobile apps use semantic versions: `desktop-v1.4.0`, `mobile-v1.4.0`.

## Changelog

Every merged pull request that changes behaviour, contracts or docs adds a line under today's date in `CHANGELOG.md`.

docs/CLOUD_INFRASTRUCTURE.md

# Cloud infrastructure

Where Bibliotheca runs and how the pieces are laid out. Decided: Kubernetes, self-hosted S3-compatible storage, Kafka, RabbitMQ, PostgreSQL, MongoDB, Redis, OpenTelemetry. Not decided: the cloud provider or data centre (open question 16).

## Environments (proposed)

| Environment | Purpose | Data |
| --- | --- | --- |
| Local | Each developer runs one service plus its dependencies with Docker Compose | Seed data only |
| Preview | A short-lived copy per pull request for clients and key services | Seed data |
| Staging | Full system, production-like, for testing releases | Anonymised or generated data; never real personal data |
| Production | Live | Real |

Each environment has its own cluster (or its own namespaces for preview), its own credentials and its own domains.

## Layout

```mermaid
flowchart TB
  internet((Internet))
  cdn[CDN and web application firewall]
  lb[Load balancer]
  subgraph k8s [Kubernetes cluster]
    ingress[Ingress: Envoy gateway]
    adminIngress[Admin ingress\nIP allowlist]
    subgraph apps [Namespaces per domain]
      svc[Service pods\n2+ replicas each]
      workers[Workers\nRust, Java, Python]
    end
    subgraph data [Stateful]
      pg[(PostgreSQL clusters\nper service, via operator)]
      mongo[(MongoDB replica sets)]
      redis[(Redis)]
      kafka[(Kafka, KRaft)]
      rmq[(RabbitMQ cluster)]
    end
    obs[OpenTelemetry Collector\nPrometheus, Tempo, Loki, Grafana]
  end
  obj[(Object storage\nSeaweedFS or Ceph RGW)]
  backup[(Off-site backups)]

  internet --> cdn --> lb --> ingress --> svc
  lb --> adminIngress --> svc
  svc --> pg & mongo & redis & kafka & rmq & obj
  workers --> rmq & obj
  pg & mongo & obj --> backup
```

## Kubernetes (proposed)

- One namespace per domain group (core, money, comms, platform, workers, data, observability).
- Every service: at least 2 replicas in production, spread across nodes and zones; resource requests and limits; liveness and readiness probes; a pod disruption budget.
- Horizontal autoscaling on CPU and, for workers, on queue depth.
- Network policies: deny all by default; allow only the connections each service needs.
- Mutual TLS between services (a service mesh such as Linkerd, or SPIFFE certificates).
- Images signed and scanned before deploy; only images from our registry run.

## Data services

| System | Production setup |
| --- | --- |
| PostgreSQL | One cluster per service, managed by an operator (such as CloudNativePG) with a primary, a replica, continuous WAL archiving and point-in-time recovery |
| MongoDB | Three-member replica sets |
| Redis | Primary and replica with Sentinel; cache only, no data we can't rebuild |
| Kafka | 3 brokers (KRaft mode), replication factor 3, min in-sync replicas 2 |
| RabbitMQ | 3-node cluster with quorum queues |
| Object storage | SeaweedFS or Ceph RGW across at least 3 nodes, with erasure coding; buckets: `quarantine`, `books`, `covers`, `documents`, `media`, `exports`, `backups` |

Running stateful systems on Kubernetes needs operational skill. If the chosen cloud offers managed PostgreSQL, Kafka or object storage, prefer them for release 1 and revisit cost later; the services don't change.

## Networking and domains (proposed)

| Domain | Points to |
| --- | --- |
| `www.<domain>` | Marketing website (CDN, server-rendered) |
| `app.<domain>` | Bibliotheca web app |
| `api.<domain>` | Gateway |
| `admin.<domain>` | Staff admin (IP allowlist or VPN) |
| `files.<domain>` | Signed download links via the CDN |

## Backups and recovery

- PostgreSQL: continuous WAL archive plus daily base backups, kept 35 days.
- MongoDB: daily snapshots plus oplog backups.
- Object storage: versioning on, replicated off-site.
- Kafka: not backed up (events are rebuilt from outboxes and services' own data).
- Restore drills monthly in staging; targets RPO 15 minutes, RTO 4 hours.

## `infra/` versus `deploy/` (proposed answer to the open question)

| Folder | Holds | Changes when |
| --- | --- | --- |
| `infra/` | Infrastructure as code: networks, clusters, node pools, DNS, CDN, managed databases, buckets, secrets stores | The platform changes (rarely) |
| `deploy/` | Kubernetes manifests, Helm charts and values per environment, Argo CD application definitions | A service is added or released (often) |

## Cost controls

- Autoscale down at night for staging and preview environments.
- Lifecycle rules: move old exports and logs to cheaper storage; delete preview environments after merge.
- Track cost per namespace; review monthly.

## Choosing a provider (checklist)

- \[ \] Region in or near the launch country, and any data residency rule met
- \[ \] Managed Kubernetes and PostgreSQL available
- \[ \] Egress pricing (books and media are download-heavy)
- \[ \] CDN presence near readers
- \[ \] Support and billing in the owner's currency

docs/DEPLOYMENT.md

# Deployment

How code goes from a pull request to production. Proposed unless marked.

## Pipeline per service

```mermaid
flowchart LR
  pr[Pull request] --> ci[CI: lint, test, contract checks, security scans, build image]
  ci --> preview[Preview environment]
  preview --> merge[Merge to main]
  merge --> stg[Deploy to staging\nArgo CD syncs]
  stg --> checks[Smoke tests, migrations check]
  checks --> prod[Promote to production\ncanary 10% then 100%]
```

- CI runs only for folders that changed (path filters), so one service's change doesn't rebuild the world.
- Every image is tagged with the Git commit SHA, signed, and scanned.
- Deploys are GitOps: CI updates the image tag in `deploy/`; Argo CD applies it.
- Production promotion needs the owner's approval in release 1.

## CI checks

| Check | Blocks merge |
| --- | --- |
| Formatting and lint (per language) | Yes |
| Unit and integration tests | Yes |
| Contract checks: `buf lint`, `buf breaking`, OpenAPI diff | Yes |
| Migration safety (new migration runs on a copy of the previous schema) | Yes |
| Dependency vulnerability scan (critical or high) | Yes |
| Static analysis for security | Yes |
| Secrets scan | Yes |
| Accessibility checks (web clients) | Yes |
| Image scan | Yes |

## Releases

- **Services:** continuous delivery; each merge can deploy. Semantic versions only for contracts, not services.
- **Web app and marketing site:** deploy on merge, like services.
- **Desktop app:** versioned releases with signed installers and auto-update (Tauri updater).
- **Mobile app:** versioned store releases every two weeks; staged rollout (10%, 50%, 100%); a remote config kill switch for risky features.
- **Breaking API changes** follow the versioning and deprecation rules in [API.md](#doc-api).

## Database migrations

- Run as a Kubernetes job before the new version starts.
- Expand then contract: add new columns or tables first, deploy code that uses both, backfill, then remove the old in a later release.
- Never rename or drop in the same release that stops using a column.

## Rollback

- Services: Argo CD rolls back to the previous image; migrations are backward-compatible, so no database rollback is needed.
- Mobile: turn off the feature with the kill switch; ship a fix.
- Data mistakes: restore from point-in-time recovery into a side database and copy back the affected rows.

## Feature flags

- Flags for every unfinished or risky feature, read from a small flag service or config, per tenant and per percentage of users.
- Remove a flag within two releases of full rollout.

## Secrets

- Stored in a secrets manager; injected at runtime; rotated on a schedule and on staff departure.
- `.env.example` in each service lists every variable with dummy values.

docs/OBSERVABILITY.md

# Observability

How we see what the system is doing. Decided: OpenTelemetry in every service from its first version, the OpenTelemetry Collector, traces in Grafana Tempo, metrics in Prometheus, errors in Sentry, W3C `traceparent` across HTTP, Kafka and RabbitMQ.

## Rules (decided)

- Java services start with the OpenTelemetry Java agent; Python and Rust use the OpenTelemetry SDKs; web and mobile clients send traces for key journeys.
- Traces start at the gateway, which ignores `traceparent` from public clients.
- Each outbox row stores `traceparent`, and the relay restores it, so a published event continues its trace.
- Every log line carries the trace ID.
- No personal data in spans, span attributes, baggage, logs or metric labels.
- Sentry handles errors only, tagged with the trace ID.
- Local environments sample every trace; production samples fewer (rate open).

## Signals

| Signal | Tool | Kept |
| --- | --- | --- |
| Traces | Tempo | 7 days |
| Metrics | Prometheus (long-term store later) | 30 days at full resolution |
| Logs | Loki (proposed) | 30 days |
| Errors | Sentry | 90 days |
| Audit | `audit` service (not observability) | 7 years |

## Logs

- Structured JSON: `timestamp`, `level`, `service`, `trace_id`, `span_id`, `tenant_id` (an ID is fine), `event`, `message`.
- Levels: `error` (someone must act), `warn` (unexpected, handled), `info` (business events), `debug` (off in production).

## Metrics every service exposes

- Request rate, error rate and duration by route (RED).
- Queue depth, consumer lag and dead-letter counts for workers.
- Database pool usage and slow queries.
- Business counters: loans started, returns, checkouts, payments failed, imports failed.

## Service level objectives (proposed)

| Journey | Objective (30 days) |
| --- | --- |
| Sign-in succeeds | 99.9% of attempts without server error |
| Desk lend or return | 99.9% succeed; 95% under 1 second |
| Open a book | 99.9% succeed; 95% under 3 seconds |
| Checkout completes after payment | 99.95% |
| Search | 99.5% succeed; 95% under 500 ms |

Alerts fire on error-budget burn rate (fast burn pages someone; slow burn opens a ticket), not on single spikes.

## Dashboards

- One overview per service (traffic, errors, latency, saturation).
- Journey dashboards for the objectives above.
- Business dashboard for the owner: sign-ups, active members, loans, sales, payouts, failed payments.
- Queue dashboard: depth, age of oldest job, dead letters.

## Open questions

- Production trace sampling rate (proposed: 10% plus 100% of errors and slow traces with tail sampling in the Collector)
- Log storage (Loki proposed)
- Remaining monitoring and on-call tools

docs/runbooks/README.md

# Runbooks

Step-by-step guides for operating Bibliotheca. Each service gets a runbook before its first production deploy, using the template below.

| Runbook | Covers |
| --- | --- |
| [incident-response.md](#doc-runbooks-incident-response) | How to run any incident |
| [dead-letter-queue.md](#doc-runbooks-dead-letter-queue) | Jobs that failed every retry |
| [payment-webhooks.md](#doc-runbooks-payment-webhooks) | Payments stuck as pending |
| `services/<name>.md` | One per service (to be written with each service) |

## Template

```markdown
# <service> runbook

## What it does and who owns it
## Dashboards and alerts (links)
## Dependencies (what breaks if they fail)
## Common alerts and what to do
### <alert name>
- What it means
- How to check (queries, dashboards)
- How to fix
- When to escalate
## Deploy and roll back
## Data fixes (with the audit note to record)
```

docs/runbooks/incident-response.md

# Incident response

## Severity

| Level | Meaning | Examples | Response |
| --- | --- | --- | --- |
| SEV1 | Core journey down for many people, money or data at risk | Nobody can sign in; payments double-charged; data leak | Page immediately; update every 30 minutes |
| SEV2 | Core journey degraded or down for some tenants | Desk lending slow for one region; one library can't import | Respond within 30 minutes |
| SEV3 | Non-core feature broken | Dashboards stale; review posting fails | Next working day |

## Steps

1. **Acknowledge** the alert and open an incident channel named `inc-<date>-<short-name>`.
2. **Assign roles:** an incident lead (decides), a fixer (investigates), a communicator (updates people).
3. **Stabilise first:** roll back the last deploy, turn off the feature flag, scale up, or fail over. Find the root cause later.
4. **Communicate:** status page for SEV1 and SEV2; tell affected libraries and schools what still works (for example, downloaded books).
5. **Resolve** and confirm with the dashboards.
6. **Write a post-incident review** within 5 working days: timeline, impact, root cause, what went well, actions with owners. No blame.

## Data incidents

If personal data may have leaked:

1. Treat it as SEV1.
2. Preserve evidence (logs, audit records); don't delete anything.
3. Tell the owner and the data protection lead at once.
4. Follow the breach notification rules of the launch country (deadlines can be short, for example 72 hours under several data protection laws).

docs/runbooks/dead-letter-queue.md

# Dead-letter queue

A job failed every retry (30 s, 2 min, 10 min, 1 h, 6 h) and moved to `<job>.dlq`. The owning team is alerted.

## Check

1. Open the queue dashboard: which queue, how many jobs, the oldest job's age.
2. Read the error recorded with the job (no personal data is in it, only IDs).
3. Find the trace by its trace ID in Tempo to see where it failed.

## Common causes

| Cause | Fix |
| --- | --- |
| A dependency was down longer than the retries | Once it is healthy, move the jobs back to the main queue |
| Bad input (a corrupt file, an invalid import row) | Mark the job failed for good; tell the person through the owning service |
| A bug | Fix and deploy, then move the jobs back |

## Moving jobs back

Use the admin script in `scripts/` (Go) to move jobs from `<job>.dlq` to `<job>` in batches of 100, watching the error rate. Jobs are idempotent, so a retry is safe.

## Record

Add a note to the incident or ticket with the queue, the count, the cause and the action.

docs/runbooks/payment-webhooks.md

# Payments stuck as pending

Orders stay `pending` because `payments` didn't get or couldn't process the provider's webhook.

## Check

1. Payments dashboard: webhook rate, signature failures, processing errors.
2. Provider dashboard: were webhooks sent? What responses did they get?
3. `payments` logs by trace ID for the affected checkouts.

## Causes and fixes

| Cause | Fix |
| --- | --- |
| Webhook endpoint unreachable | Fix routing; ask the provider to resend, or use their event list API |
| Signature verification failing | Check the webhook secret matches the provider's; rotate if needed |
| Processing error | Fix and redeploy; events are idempotent, so resending is safe |

## Reconcile

Run the reconciliation job: it asks the provider for every payment in the window and updates any that are `succeeded` or `failed` at the provider but `pending` with us. Never mark a payment paid by hand without the provider's confirmation; record any manual action in `audit`.

docs/adr/README.md

# Architecture decision records

One file per significant decision: the context, the choice, its consequences and the options rejected. A record is never edited after it is accepted; a new record supersedes it.

| # | Decision | Status |
| --- | --- | --- |
| [0001](#doc-adr-0001-record-architecture-decisions) | Record architecture decisions | Accepted |
| [0002](#doc-adr-0002-microservices-database-per-service) | Microservices with a database per service | Accepted |
| [0003](#doc-adr-0003-java-spring-boot-services) | Java and Spring Boot as the default for services | Accepted |
| [0004](#doc-adr-0004-javascript-no-typescript) | JavaScript, not TypeScript, in web clients | Accepted |
| [0005](#doc-adr-0005-kafka-events-rabbitmq-jobs) | Kafka for events, RabbitMQ for jobs | Accepted |
| [0006](#doc-adr-0006-postgresql-default-mongodb-limited) | PostgreSQL by default, MongoDB for a few services | Accepted |
| [0007](#doc-adr-0007-tenants-are-organisations) | Tenants are organisations, with row-level security | Accepted (RLS proposed) |
| [0008](#doc-adr-0008-one-app-per-platform) | One app per platform, with four account types | Accepted |
| [0009](#doc-adr-0009-schools-on-library-tenancy) | Schools built on library tenancy plus a `classroom` service | Proposed |
| [0010](#doc-adr-0010-versioned-contracts) | Versioned contracts: OpenAPI and Protobuf | Accepted (Protobuf proposed) |
| [0011](#doc-adr-0011-opentelemetry-from-day-one) | OpenTelemetry from the first version | Accepted |
| [0012](#doc-adr-0012-readium-lcp-copy-protection) | Readium LCP for copy protection | Accepted |
| [0013](#doc-adr-0013-tauri-desktop-reuses-web) | Tauri desktop app reusing the web app | Accepted |
| [0014](#doc-adr-0014-compose-multiplatform-mobile) | Compose Multiplatform for Android and iOS | Proposed |
| [0015](#doc-adr-0015-object-storage-not-minio) | Object storage without MinIO | Proposed |
| [0016](#doc-adr-0016-envoy-gateway) | Envoy as the gateway | Proposed |
| [0017](#doc-adr-0017-separate-staff-admin) | A separate internal staff admin app | Accepted |
| [0018](#doc-adr-0018-release-in-batches) | Ship in batches, release 1 first | Accepted |
| [0019](#doc-adr-0019-pricing-model) | Pricing: fee by plan, no fee on donations, licence types | Accepted |

## Template

```markdown
# NNNN. Title

- Status: Proposed | Accepted | Superseded by NNNN
- Date: YYYY-MM-DD

## Context
## Decision
## Consequences
## Alternatives considered
```

docs/adr/0001-record-architecture-decisions.md

# 0001. Record architecture decisions

- Status: Accepted
- Date: 2026-12-14

## Context

Many decisions were made quickly during planning and live in `plan.md` in date order. New developers need to know why, not only what.

## Decision

Record every significant decision as a short ADR in `docs/adr/`. `plan.md` stays as the planning log.

## Consequences

- Changing a decision means writing a new ADR that supersedes the old one.
- Reviews of architectural pull requests check for an ADR.

## Alternatives considered

- Only `plan.md`: hard to find the reasons for one decision later.

docs/adr/0002-microservices-database-per-service.md

# 0002. Microservices with a database per service

- Status: Accepted (owner's decision, 2026-12-10)
- Date: 2026-12-14

## Context

The product spans lending, commerce, schools, media and machine learning, with very different load and failure patterns. The owner wants independent systems from the start.

## Decision

Build Bibliotheca as microservices. Each service owns its database; no service reads another's. Services talk only through contracts in `contracts/`.

## Consequences

- Each service deploys, scales and fails on its own.
- Cross-service workflows need events, outboxes, idempotent consumers and sagas.
- More operational work: about 23 services in release 1, each with its own database, pipeline, dashboards and runbook.
- Reporting across services is built from events (`analytics`), not joins.

## Alternatives considered

- A modular monolith with the same module boundaries, split later: much less operational work early. Rejected by the owner in favour of microservices from the start.

docs/adr/0003-java-spring-boot-services.md

# 0003. Java and Spring Boot as the default for services

- Status: Accepted (owner's decision, 2026-12-10)
- Date: 2026-12-14

## Context

Most services are business logic over PostgreSQL with REST, Kafka and RabbitMQ. A service may use another language if its workload needs it (decided 2026-12-11).

## Decision

Java (21 or later) and Spring Boot are the default. Rust is used for heavy workers (media, search, files, imports, similar-text). Python is used for recommendations, translations and server read-aloud.

## Consequences

- Mature libraries for every integration we need; the OpenTelemetry Java agent gives tracing with little code.
- Virtual threads help services with many open connections (`chat`).
- Three backend languages to hire for and maintain.

## Alternatives considered

- Go for services (the owner's earlier plan and skill set): lighter runtime, but the owner chose Java.

docs/adr/0004-javascript-no-typescript.md

# 0004. JavaScript, not TypeScript, in web clients

- Status: Accepted (owner's decision, 2026-12-11)
- Date: 2026-12-14

## Context

The marketing site, web app and staff admin use Next.js. The owner doesn't like TypeScript.

## Decision

No TypeScript files anywhere in the project. Web clients use JavaScript, with JSDoc comments to document shapes.

## Consequences

- Runtime performance is the same: TypeScript compiles to JavaScript, and Node.js can run TypeScript by stripping types, so speed was never a difference.
- Less type checking at API boundaries. Mitigations: API clients generated from OpenAPI specs, runtime validation of responses in development, contract tests, and JSDoc.
- Third-party libraries written in TypeScript can still be used.

## Alternatives considered

- TypeScript: stronger type checks as the codebase grows; rejected by the owner.
- JavaScript with editor type checking from JSDoc: available later without changing files.

docs/adr/0005-kafka-events-rabbitmq-jobs.md

# 0005. Kafka for events, RabbitMQ for jobs

- Status: Accepted (both chosen by the owner; the split rule is proposed)
- Date: 2026-12-14

## Context

Services need to share facts ("a book was returned") with many listeners, and to hand out work ("scan this file") to one worker with retries.

## Decision

- Kafka carries events: durable, ordered per key, replayable, many consumer groups.
- RabbitMQ carries jobs: one worker per job, retries with delays, dead-letter queues.
- Both are versioned and defined in Protobuf.

## Consequences

- Two brokers to run and monitor.
- Clear rule for developers: "did something happen?" → Kafka; "do this work" → RabbitMQ.

## Alternatives considered

- Kafka only: workable, but retries and dead letters are clumsier.
- RabbitMQ only: no replay for analytics and new listeners.

docs/adr/0006-postgresql-default-mongodb-limited.md

# 0006. PostgreSQL by default, MongoDB for a few services

- Status: Accepted (both chosen by the owner; `books` on PostgreSQL decided 2026-12-11; the service split is proposed)
- Date: 2026-12-14

## Context

Most data has strict rules (approvals, rights, money, tenancy). Some data is high-volume and document-shaped (reading progress, notes, messages).

## Decision

PostgreSQL for every service except `chat`, `notes`, `reading`, `notification` and `recommendations`, which use MongoDB. PostGIS in `library` for "near me".

## Consequences

- Row-level security and transactions where rules matter.
- Two database technologies to back up and operate.

## Alternatives considered

- MongoDB for `books` (earlier proposal): rejected because approvals, rights and library isolation need strict rules.

docs/adr/0007-tenants-are-organisations.md

# 0007. Tenants are organisations, with row-level security

- Status: Accepted (tenants as organisations decided 2026-12-14; row-level security proposed)
- Date: 2026-12-14

## Context

Many libraries, schools and authors share the platform. Readers join several of them.

## Decision

- Tenants are organisations only: author organisations, libraries and schools. Readers are users.
- Tenant-owned rows carry `tenant_id`, protected by PostgreSQL row-level security set from the verified token.
- Staff tokens are scoped to one tenant at a time; reader tokens are not.

## Consequences

- A bug in one handler can't leak another tenant's data, because the database refuses it.
- Cross-tenant reader views ("my loans everywhere") need a reader-scoped policy, not a bypass.

## Alternatives considered

- A database per tenant: strong isolation, unmanageable at thousands of tenants.
- Readers as tenants: would turn every person into an organisation; rejected.

docs/adr/0008-one-app-per-platform.md

# 0008. One app per platform, with four account types

- Status: Accepted (owner's decision, 2026-12-14). Supersedes the 11-app decision of 2026-12-11.
- Date: 2026-12-14

## Context

Eleven separate audience apps meant eleven builds, store listings and update cycles, and people with several roles had to install several apps.

## Decision

One Bibliotheca app on web, desktop and mobile. It shows the interface for the active account type (reader, author, library, school), chosen in an account switcher. The marketing website and the staff admin are separate.

## Consequences

- One sign-in and one install for every role.
- Account types must be separate feature modules, loaded only when used.
- App store review sees one app used by children and adults; children's rules must hold inside it.

## Alternatives considered

- 11 audience apps (the previous decision).

docs/adr/0009-schools-on-library-tenancy.md

# 0009. Schools built on library tenancy plus a `classroom` service

- Status: Proposed
- Date: 2026-12-14

## Context

Schools are a standalone account type in release 1 (decided). They need registration, a school library, lending and licences, which libraries already have, plus classes, teachers, assignments and graduation, which they don't.

## Decision

- A school is a tenant of type `school` in `library`, reusing registration, verification, plans and the school library.
- A new `classroom` service owns levels, classes, enrolments, assignments, materials, school rules, transfers, graduation and school reports.
- Class licences are sold by `store` and enforced by `borrow`.

## Consequences

- Most school features reuse tested library code.
- `classroom` must stay the only owner of class data; other services use its events.

## Alternatives considered

- A separate `schools` service duplicating registration and the library: more code, two ways to do the same thing.

docs/adr/0010-versioned-contracts.md

# 0010. Versioned contracts: OpenAPI and Protobuf

- Status: Accepted (versioning and OpenAPI decided; Protobuf and buf proposed)
- Date: 2026-12-14

## Context

Services are written in several languages and deployed independently. Breaking a contract silently would break other services.

## Decision

- REST: OpenAPI 3.1, version in the path (`/v1`).
- Events and jobs: Protobuf in `contracts/proto/`, version in the name and package.
- CI runs `buf lint`, `buf breaking` and an OpenAPI diff; a breaking change without a new version fails.
- Old versions live at least 6 months after a new one ships.

## Consequences

- Clients and stubs are generated for every language.
- Contract changes are their own pull requests, merged first.

## Alternatives considered

- JSON Schema for events: weaker tooling for breaking-change checks.

docs/adr/0011-opentelemetry-from-day-one.md

# 0011. OpenTelemetry from the first version

- Status: Accepted (owner's decision, 2026-12-10)
- Date: 2026-12-14

## Context

With dozens of services, a single request crosses many systems. Without tracing from the start, failures are hard to find.

## Decision

Every service sends traces, metrics and logs through the OpenTelemetry Collector from its first version. Traces go to Grafana Tempo, metrics to Prometheus, errors to Sentry. W3C trace context crosses HTTP, Kafka and RabbitMQ, including through outboxes.

## Consequences

- No personal data may go into spans, attributes or baggage.
- Sampling must be tuned for production cost (open question).

## Alternatives considered

- Vendor-specific agents: lock-in.

docs/adr/0012-readium-lcp-copy-protection.md

# 0012. Readium LCP for copy protection

- Status: Accepted (owner's decision, 2026-12-11)
- Date: 2026-12-14

## Context

Authors choose whether their books are copy-protected; protected books open on up to 5 devices per reader (decided). Libraries need loans that end by themselves.

## Decision

Use Readium LCP for protected e-books in the apps. The license server is based on the open-source Readium LCP server; licences are issued by `files` when `borrow` allows access.

## Consequences

- Production use needs EDRLab certification and a yearly fee; production client libraries come from EDRLab after signing their terms.
- Web and desktop readers need a separate protection approach (deterrents: streaming, no print, watermarks) unless an LCP module covers them.
- If certification isn't ready, release 1 launches with protection off and authors are told.

## Alternatives considered

- Building our own DRM: insecure and expensive.
- Adobe DRM: higher costs and closed.

docs/adr/0013-tauri-desktop-reuses-web.md

# 0013. Tauri desktop app reusing the web app

- Status: Accepted (Rust desktop decided 2026-12-10; desktop reusing web designs decided 2026-12-14)
- Date: 2026-12-14

## Context

Desktop is used mostly at library desks and by readers who prefer a window app. Designing and building a separate desktop interface would double the work.

## Decision

The desktop app is a Tauri 2 shell around the web app's static build. Native additions only: menus, auto-update, file access, offline storage, scanner readiness.

## Consequences

- The web app behind sign-in must build as static, client-rendered pages.
- Desktop gets web features on the same day.

## Alternatives considered

- A native desktop UI: more work, no clear benefit for these users.

docs/adr/0014-compose-multiplatform-mobile.md

# 0014. Compose Multiplatform for Android and iOS

- Status: Proposed (Kotlin decided 2026-12-10)
- Date: 2026-12-14

## Context

The mobile app must be written in Kotlin for Android and iOS. Writing a separate Swift UI would double the work.

## Decision

Use Compose Multiplatform for a shared UI on Android and iOS, with platform code only where needed (the Readium reader, LCP, camera scanning, push).

## Consequences

- Compose Multiplatform for iOS has been stable since version 1.8.0 (May 2025).
- The e-book reader uses the Readium Kotlin toolkit on Android and the Swift toolkit on iOS, behind one shared interface.
- Some iOS-native polish needs platform code.

## Alternatives considered

- Kotlin Multiplatform for logic only, with SwiftUI screens: more native, about twice the UI work.

docs/adr/0015-object-storage-not-minio.md

# 0015. Object storage without MinIO

- Status: Proposed (self-hosted S3-compatible storage decided 2026-12-10; the server is open)
- Date: 2026-12-14

## Context

Files live in a self-hosted, S3-compatible bucket (decided). MinIO was the usual choice, but its community edition stopped publishing binaries and images in October 2025, entered maintenance mode in December 2025, and its repository was archived in February 2026.

## Decision

Do not use MinIO community edition. Choose between SeaweedFS and Ceph RGW (or a cloud provider's managed object storage if that is cheaper to run). Services only use the S3 API, so the choice can change.

## Consequences

- No vendor-specific features in code; only the S3 API.
- Evaluate both options with a small load test before release 1.

## Alternatives considered

- MinIO built from source: no maintained upstream; rejected.

docs/adr/0016-envoy-gateway.md

# 0016. Envoy as the gateway

- Status: Proposed
- Date: 2026-12-14

## Context

Every client request needs routing, TLS, JWT checks, rate limits and trace start.

## Decision

Start with Envoy (configuration, with Redis-backed rate limits). Build a Rust gateway on Pingora only if Envoy proves too slow.

## Consequences

- No gateway code to maintain at first.
- The gateway is never the only access check; services check again.

## Alternatives considered

- Spring Cloud Gateway: another Java service on the hot path.
- A Rust gateway from the start: effort without proven need.

docs/adr/0017-separate-staff-admin.md

# 0017. A separate internal staff admin app

- Status: Accepted (owner's decision, 2026-12-14)
- Date: 2026-12-14

## Context

Staff can approve libraries, read identity results, issue refunds and access tenant data. A bug in the public app must not reach these powers.

## Decision

The staff admin is a separate Next.js app on its own domain, behind an admin gateway with two-step sign-in and an IP allowlist or VPN. Every action is recorded in `audit`.

## Consequences

- Two web deployments instead of one.
- Staff tooling can be dense and keyboard-driven without affecting the public app.

## Alternatives considered

- Staff screens inside the web app: larger attack surface.

docs/adr/0018-release-in-batches.md

# 0018. Ship in batches, release 1 first

- Status: Accepted (owner's decision, 2026-12-14)
- Date: 2026-12-14

## Context

The full scope is 33 services and 264 screens. Building everything before anyone uses it risks never shipping.

## Decision

Release 1 holds the basics, including schools. Community, money and growth, library and integrations, rich media and intelligence follow as separate batches. See ROADMAP.md.

## Consequences

- Release 1 needs about 23 services.
- Later features are designed now (every screen is in the design doc) but built later.

## Alternatives considered

- Everything in one release: no early feedback; rejected.

docs/adr/0019-pricing-model.md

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

docs/plan.md

# Plan

## Technology stack (2026-12-10)

### Context

The project restarted from a clean slate on 2026-12-10. Purpose, product scope and first version are not agreed yet; the stack was chosen first.

### Decisions (chosen by the project owner)

| Area | Choice |
| --- | --- |
| Backend | Java, Spring Boot |
| Frontend and web app | Next.js, in JavaScript. No TypeScript anywhere in the project |
| Mobile (Android and iOS) | Kotlin |
| Desktop | Rust |
| Core engines, not yet defined | Rust |
| Recommendation system | Python |
| Translations | Python, with machine learning |
| Databases | PostgreSQL, MongoDB |
| Cache | Redis |
| Event streaming | Kafka |
| Job queue and broker | RabbitMQ, run by custom workers |
| File storage | S3-compatible bucket, self-hosted locally |
| Email | Resend |
| Containers | Kubernetes |
| Monitoring and DevOps | Prometheus, Grafana, Sentry, others to be chosen |
| Discoverability | SEO, AEO |
| API documentation | OpenAPI |
| Tracing and telemetry | OpenTelemetry, OpenTelemetry Collector, Grafana Tempo |

### Explicitly open questions

- What the project is for, and which goal wins in a conflict
- Which product comes first, and what its first version includes
- What the Rust core engines do
- Which data goes in MongoDB rather than PostgreSQL
- Mobile and desktop frameworks
- Service boundaries (proposal below, not agreed)
- Which S3-compatible server to use
- The remaining monitoring and DevOps tools

## Architecture (2026-12-10)

### Decisions (chosen by the project owner)

- Microservices.
- Each service has its own database. No service reads another's database.
- A job queue and broker is part of the system.
- Files live in an S3-compatible bucket, hosted locally.

### Proposed service map (not agreed)

Superseded in part by the project structure below.

| Service | Owns | Storage |
| --- | --- | --- |
| Gateway | Routing, rate limits | Redis |
| Identity | Users, roles, login | PostgreSQL |
| Catalogue | Books, authors, editions | MongoDB |
| Lending | Copies, loans, holds, fines | PostgreSQL |
| Media | File records, access rights | PostgreSQL, S3 bucket |
| Store | Stock for sale, orders, payments | PostgreSQL |
| Notification | Email delivery history | PostgreSQL |
| Recommendation | Activity, suggestions | MongoDB |

### Proposed messaging rule (not agreed)

- Kafka: facts several services may care about ("book returned").
- RabbitMQ: one job for one worker ("send this email").

## Observability (2026-12-10)

### Decisions

- Every service sends telemetry to an OpenTelemetry Collector from its first version. Traces go to Grafana Tempo, metrics to Prometheus.
- Java services start with the OpenTelemetry Java agent. Python and Rust use the OpenTelemetry SDKs.
- Trace context uses the W3C `traceparent` header across HTTP, Kafka and the job queue.
- Each outbox row stores `traceparent`, and the publisher restores it. Otherwise the published message starts an unrelated trace.
- Traces start at the Gateway, which ignores `traceparent` from public clients.
- Every log line carries the trace ID.
- No personal data in spans or baggage.
- Sentry handles errors only, tagged with the trace ID.
- Local environments sample every trace; production samples fewer.

### Explicitly open questions

- The production sampling rate
- Where logs are stored

## Project structure (2026-12-10)

### Decisions (chosen by the project owner)

- Top level: `clients/`, `contracts/`, `deploy/`, `infra/`, `services/`.
- Clients: `admin`, `desktop`, `mobile`, `web`, divided by audience as listed under Clients and design.
- Services: `analytics`, `audit`, `auth`, `authors`, `awards`, `books`, `borrow`, `chat`, `email`, `files`, `gateway`, `inventory`, `invoice`, `ledger`, `library`, `marketing`, `media`, `membership`, `notes`, `notification`, `payments`, `reading`, `recommendations`, `room`, `search`, `store`, `support`, `translations`, `users`, `video`, `voice`.
- `media` is one service with two parts, `media/audio` and `media/video`.
- `borrow` covers all lending. There is no separate lending service.
- Folder names are lowercase.
- Each folder under `services/` is a system on its own.

### Explicitly open questions

- How responsibilities divide between `auth` and `users`
- How `Email` differs from `Notification`
- Who uses `Chat`, and for what
- What `library` does
- Which services are built first
- How `deploy/` differs from `infra/`
- Where the Rust engines live

## Tenancy and authors (2026-12-10)

### Decisions (chosen by the project owner)

- The system serves many separate libraries (multi-tenant).
- Authors have their own accounts, so `authors` stays separate from `books`.
- Libraries do not share a book catalogue; each library has its own.
- Libraries and authors both sell in the store.

### Proposed (not agreed)

- One login per person, with memberships and roles per library.
- Shared tables with a tenant ID, enforced by PostgreSQL row-level security.
- An author account is a tenant too, so a book belongs to one library or one author.
- An author profile can exist without an account and be claimed later.

### Explicitly open questions

- Which country the platform launches in (decides the payment provider)
- Whether the platform takes a commission on sales

## Service purposes (2026-12-10)

### Decisions (chosen by the project owner)

| Service | Purpose |
| --- | --- |
| `files` | Records the location of every document and retrieves them for the admin dashboard |
| `media` | Stores and processes audiobooks (`audio/`) and video books (`video/`) |
| `room` | Virtual book clubs for authors and fans |
| `video` | Video calls, for libraries and authors |
| `voice` | Audio calls, for libraries and authors |
| `notes` | Note taking |
| `reading` | Reading progress, which `awards` depends on |
| `awards` | Rewards regular users for daily progress |
| `translations` | Translates documents into other languages with machine learning, written in Python |

`video` and `voice` stay separate, so one failing does not take down the other.

## Planning agenda (2026-12-10)

### Decisions (chosen by the project owner)

- No coding yet. Every area is planned in depth first.

### Proposed order (not agreed)

1. Purpose, users and revenue
2. Features and rules of each service
3. Data owned by each service
4. APIs, events and jobs
5. Security, privacy and moderation
6. Clients and design
7. Rust engines and recommendations
8. Failure handling and testing
9. Infrastructure, delivery and monitoring
10. SEO and AEO
11. Build order

## Purpose, users and revenue (2026-12-10)

### Decisions (chosen by the project owner)

- Users include internal office staff, besides readers, authors, librarians, library owners, platform admins and support staff.
- Main goal: bring the library closer to people by connecting readers, libraries and authors in a triangle, each with the other two, and opening up resources that people cannot easily reach.
- Access barriers that matter most: distance, rarity, cost, disability.
- Language is handled by machine learning; poor internet by offline access.
- Readers can search across all libraries.
- Delivering physical books is left for later.
- The platform takes a share of reader memberships.
- Both the platform and each library have internal offices.
- Subscriptions are paid both by readers to libraries and by libraries to the platform.
- Revenue: commission on sales, and library membership subscriptions.
- The launch country is not decided.

### Proposed (not agreed)

- Until a country is chosen: store a currency with every amount, hide the payment provider behind one interface, and make tax rules configurable.
- Chat gives each library one shared inbox; `support` handles problems with the platform.
- Staff get access by department, and sensitive actions are logged.
- A `search` service indexes every library's public listings.
- Libraries can buy lending licences for authors' books.
- Translating a book needs the rights holder's permission, unless it is public domain or openly licensed.

### Explicitly open questions

## Group A: gateway, auth, users, library (2026-12-10)

### Decisions (chosen by the project owner)

- A library registers itself with a form: number of branches, location, and copies of its government registration documents as proof that it exists.
- A library holds a platform licence, monthly or yearly by subscription.
- A library's subscription price depends on its number of memberships, not its branches.
- One membership covers all of that library's branches.
- Free and sponsored members do not count towards a library's price.
- Each library chooses whether a family shares one membership.
- The age at which a child's account becomes their own follows the law of their country.
- Children can have accounts, linked to a family account. Parents can see what their children read.
- A reader searches from their dashboard, sees libraries nearby, and chooses which to join. A reader can hold memberships with several libraries.

### Proposed (not agreed)

- Users owns the person. Library owns the organisation, its branches and its staff. Membership owns plans, members and renewals.
- Verification (documents) and licence (subscription) are separate statuses.
- A library pays after approval, not before.
- A lapsed licence gets a 14-day grace period, then blocks new loans, sales and members. Existing loans and purchases are unaffected.
- Documents are private, encrypted, malware-scanned, and visible only to the verification office.
- Member prices come in bands, counting active members only.
- Users owns family links. A child can see that a parent can see their reading; private notes stay private.
- Children cannot message or call adults outside the family by default, and purchases need a parent's approval.
- Staff tokens are tied to one library. Reader tokens are not, so a reader sees their own records across every library.

## Group B: books, authors, files, media, search (2026-12-10)

### Decisions (chosen by the project owner, 2026-12-11)

- An author's book needs platform approval before publication.
- Anyone can join as an author, after an identity check.
- Visitors without an account can see book, author and library pages, and can search.
- A free account gets three free reads within one 21-day period. Only books whose author or library opts in are included.

### Proposed (not agreed)

- A book has one or more formats (print, e-book, audiobook, video book). Borrow owns the loanable copies.
- Every book carries a rights record, age rating and accessibility details.
- Librarians add books by ISBN lookup, bulk import (CSV, MARC) or by hand.
- Withdrawing a book stops new loans and sales; existing ones are unaffected.
- A copyright complaint can hide a book while moderation reviews it.
- Authors can publish under a pen name; only verification sees the legal name.
- Files asks the owning service before issuing a short-lived link.
- Author checks come in stages: email, phone and MFA to join; ID and selfie before the first book; bank and tax details before the first payout.
- An outside provider runs the ID check. We store the result, not the ID.
- Each book also gets an authorship check: a signed declaration and a plagiarism scan, since an ID does not prove who wrote a book.
- Search groups results by ISBN and shows which libraries have the book.

## Group C: borrow, reading, notes, awards (2026-12-11)

### Decisions (chosen by the project owner)

- Libraries can charge late fines.
- Awards are badges only.
- Librarians can see their members' reading progress.
- Digital books are unlimited by default: members open them with no loan. Loans exist only where the author or rights holder sets a limit.

### Proposed (not agreed)

- Each library sets its own loan rules; the platform supplies defaults: 14-day print loans, 5 books at once, 2 renewals, 3 days to collect a hold.
- Holds are first come, first served. A book with a hold cannot be renewed.
- A digital loan ends automatically.
- Offline reading works with or without a loan.
- Fines are capped at the book's price, never charged to children, and the platform takes no share.
- Librarians see progress only for their own library's books, never notes, and readers are told.
- Borrow's database guarantees a copy has only one active loan.
- Reading syncs progress across devices and publishes a daily summary.
- Notes are private by default and kept after a loan ends.
- A daily goal earns awards. Children are left out of public rankings.

## Group D: chat, room, video, voice, notification, email, support (2026-12-11)

### Decisions (chosen by the project owner)

- Readers can message each other privately.
- Readers, libraries and authors can all create rooms, including private rooms such as student groups.
- Libraries and authors start calls; readers request one.

### Proposed (not agreed)

- Chat carries reader-library, reader-author and library-author conversations, and the messages inside rooms.
- Authors choose who can message them.
- A first message from a stranger arrives as a request. Adults cannot message children outside their family.
- A child needs a parent's approval to create or join a room.
- Moderators read private messages only when someone reports them.
- Rooms have a current book, a schedule, moderators, and discussion by chapter that hides spoilers.
- Video and voice cover private calls, room sessions and live events. Recording needs everyone's consent.
- Notification picks the channel (in-app, push, email) and respects preferences and quiet hours. Email only sends.
- Urgent and bulk messages use separate queues.
- Support routes tickets to the right office and owns reports of abuse.

## Group E: store, inventory, payments, invoice, ledger, marketing (2026-12-11)

### Decisions (chosen by the project owner)

- The platform earns 10% on every book sold, membership sold and donation. It is added on top of the seller's price and paid by the customer: a book priced 1,000 costs 1,100.
- The seller's price can be split between library and author by agreement.
- Digital books can be refunded within 7 days if less than 10% was read.
- Printed books are collected from a branch for now.
- The seller's share covers the payment provider's fee.
- Libraries and authors can both receive donations.

### Proposed (not agreed)

- One checkout becomes one order per seller.
- Authors sell digital books only until delivery is added.
- Customers see the full price, including the 10%, from the start.
- A refund returns the 10% too.
- Both sides accept a split agreement. Each order saves a copy of the split, so later changes do not affect past sales.
- Money is stored as whole numbers in the currency's smallest unit.
- Digital purchases start on the website, because app stores charge commission on digital sales inside mobile apps.
- Checkout holds stock for 15 minutes.
- Payments owns one-off payments, both subscriptions, refunds and payouts. It never stores card details.
- The ledger is double-entry and append-only.
- Invoices have sequential numbers and are stored through Files.
- Whoever creates a discount pays for it.

### Explicitly open questions

- Whether the 10% applies to lending licences sold to libraries

## Group F: analytics, recommendations (2026-12-11)

### Decisions (chosen by the project owner)

- Authors see totals only, never individual readers.

### Proposed (not agreed)

- Analytics only listens to events. Readers, authors, libraries and the platform each get their own dashboard.
- Recommendations favour books from the reader's own libraries, explain each suggestion, and label paid placements.
- Children only get age-appropriate suggestions.

## Data (2026-12-11)

### Decisions (chosen by the project owner)

- `books` uses PostgreSQL instead of the MongoDB proposed earlier, because approvals, rights and library isolation need strict rules. Flexible fields use JSONB.
- Account deletion waits 30 days, then erases personal data. Financial records stay as long as the law requires, without the profile.

### Proposed (not agreed)

| Database | Services |
| --- | --- |
| PostgreSQL | auth, users, library (with PostGIS), books, authors, files, media, borrow, awards, room, video, voice, email, support, store, inventory, payments, invoice, ledger, marketing, analytics, audit |
| MongoDB | chat, notes, reading, notification, recommendations |
| Redis | gateway |
| Tantivy index | search |

- Every record has a UUIDv7 ID and UTC timestamps. Library-owned records also carry a tenant ID.
- Services that publish events have an outbox table, and services that consume them record processed event IDs.
- `books` stores details only. The file itself is in the S3 bucket, its address is in `files`, and `books` keeps the file ID.
- `books` tables: `books`, `book_formats`, `book_contributors`, `book_rights`, `book_approvals`. ISBN belongs to a format, not a book, because each format has its own.

## Communication (2026-12-11)

Diagrams of every system, flow and state: `mock-ups/system-map.html`.

### Decisions (chosen by the project owner)

- RabbitMQ is the job queue.
- Every API is versioned: REST paths, Kafka events and RabbitMQ jobs.

### Proposed (not agreed)

- REST versions go in the path, such as `/v1/loans`. Event and job versions go at the end of the name, such as `borrow.loan.started.v1`.
- A new version is made only for a breaking change. Adding an optional field is not breaking and keeps the version.
- When a version changes, the old one keeps working for at least 6 months and is marked deprecated. Responses carry `Deprecation` and `Sunset` headers, and the Gateway logs who still calls it.
- A publisher sends both versions of an event until every listener has moved to the new one.
- Kafka events and RabbitMQ jobs are defined in Protobuf, in `contracts/`. REST stays OpenAPI with JSON.
- Protobuf packages carry the version, such as `bibliotheca.borrow.v1`.
- CI runs `buf lint` and `buf breaking` on every change to `contracts/`, so a breaking change without a new version fails.
- Removed Protobuf fields are marked `reserved`; field numbers are never reused. Money and other fields where 0 means something use `optional`.
- REST when the caller needs an answer now; Kafka for facts that have happened; RabbitMQ for one job done by one worker.
- Event names follow `service.thing.happened.v1`, such as `borrow.loan.started.v1`.
- Events carry IDs, not personal data, so erasing an account does not mean rewriting Kafka's history.
- Failed jobs retry with growing delays, then move to a dead-letter queue that alerts staff.
- REST: 2-second default timeout, idempotency keys on payments and orders, RFC 9457 errors, cursor pagination.

| Event | From | Main listeners |
| --- | --- | --- |
| Account registered | auth | users, notification |
| Account suspended or deleted, family link changed | users | every service holding personal data |
| Library approved, licence lapsed | library | borrow, store, search, notification |
| Membership started or ended | library | borrow, analytics, notification |
| Book published or withdrawn | books | search, borrow, store, recommendations |
| Loan started, book returned, hold ready | borrow | notification, search, analytics |
| Daily reading completed | reading | awards, analytics, recommendations |
| Payment succeeded, failed or refunded | payments | store, library, ledger, invoice |
| Order completed | store | inventory, analytics, recommendations |
| Content reported | support | notification |

## Security and privacy (2026-12-11)

### Decisions (chosen by the project owner)

- MFA is required for staff, library owners, librarians and authors, and optional for readers.
- Authors choose whether their books are copy-protected. Protected books open on up to 5 devices per reader.
- An `audit` service keeps an append-only record of sensitive actions.

### Proposed (not agreed)

- Passwords hashed with Argon2id. Access tokens last 10 minutes; refresh tokens change on every use.
- Every service checks role and ownership, and denies by default. The Gateway check is never the only one.
- Services authenticate to each other, and Kubernetes allows only the connections each one needs.
- Protected books are encrypted with Readium LCP.
- Uploads are checked for type and size and virus-scanned before use.
- Secrets never go in Git.
- Moderation: report, review, then warn, hide, suspend or ban, with one appeal to a different reviewer.
- Users can download their data. Support access to a library's data is approved, time-limited and logged.

## Clients and design (2026-12-11)

### Decisions (chosen by the project owner)

- Design is handed to an outside designer, using `design-brief/`. The HTML mock-ups are no longer being worked on; they stay only as a rough reference.
- Clients are separated by audience, as 11 apps: `admin`; `web/main`, `web/user`, `web/library`, `web/author`; and `user`, `library` and `author` apps under both `mobile` and `desktop`.
- `web/main` is the company's website and marketing site.
- Readers, libraries and authors can each do the same things on every device.
- Readers' notes work on the web, tablets and wide folding phones.
- `web`, `mobile` and `desktop` each have a `shared` folder.
- The look is warm like an old library, but modern. The interface uses glass panels and a modern software-product style. Mock-up: `mock-ups/mockups.html`.

### Proposed (not agreed)

- One login works across every app.
- One set of design tokens covers colours, type and spacing in every client.
- Every screen meets WCAG 2.2 AA.
- The book reader offers light, dark and sepia themes, adjustable text, a dyslexia-friendly font and read-aloud.

### Explicitly open questions

- How to sell inside mobile apps, where app store fees may exceed the 10%

## Heavy workloads and Rust engines (2026-12-11)

### Decisions (chosen by the project owner)

- A service can be written in any language. Services share only what is in `contracts/`.
- Tooling outside `services/` can use another language, such as Go.
- `scripts/` is written in Go.
- No TypeScript anywhere in the project.

### Proposed (not agreed)

- Rust engines, each run as a RabbitMQ worker so bursts form a queue instead of a spike:
- `media`: converts audio and video for streaming. ffmpeg does the conversion; Rust controls it and packages the output.
- `search`: indexing and queries, built on Tantivy.
- The similar-text check for authorship, run when a book is submitted.
- `files`: type checks, virus scans, reading EPUB and PDF files, and Readium LCP encryption.
- Bulk catalogue import from CSV and MARC files.
- Calls (`video`, `voice`) use an existing media server, such as LiveKit or mediasoup, instead of one built in-house.
- The Gateway starts with an existing proxy, such as Envoy. Rust (Pingora) only if that proves too slow.
- `chat` stays in Java, using virtual threads for many open connections.
- `translations`, `recommendations` and read-aloud stay in Python; their load is on graphics processors, not the main processors.

## Apps and account types (2026-12-14)

### Decisions (chosen by the project owner)

- The 11 audience apps are replaced by five apps:
- a marketing website, separate from the web app;
- one Bibliotheca app on web, desktop and mobile, used by every account type;
- a staff admin app, separate and internal only.
- The desktop app reuses the web app's designs.
- There are four account types: reader, author, library and school. Each has its own interface, navigation and features inside the one app.
- Tenants are organisations only: authors, libraries and schools. Readers are users who join tenants.
- One sign-in per person, with an account switcher between roles.

### Proposed (not agreed)

- Client folders: `clients/marketing`, `clients/web`, `clients/admin`, `clients/mobile`, `clients/desktop`. The per-audience folders are removed; each app keeps account types as feature modules.
- The staff admin runs on its own domain with extra access limits.
- The marketing site renders on the server for search engines.

## Schools (2026-12-14)

### Decisions (chosen by the project owner)

- Schools are a standalone account type and ship in release 1.
- They cover primary schools, secondary schools and universities.
- School roles: school admin, school library, teacher, student, parent.
- Teachers assign books to classes, with due dates, and add class materials.
- Parents see the books and materials assigned to their children.
- Every book in the school library can be reached from the app, as a soft copy (opened in the app) or a hard copy (collected from the school library).
- No app can print a book or material.
- Everyone has one account. Students with email join by invite, or by activating a membership the school offers through a notification.
- Primary pupils' accounts are created by the school from its class list. Pupils sign in with a school code and a QR card or picture password, and a parent is invited to link the account.
- Student accounts are managed by the school for the length of the membership.
- A school can transfer a student's profile to another school on request.
- A graduated student shows as graduated and loses class licences, membership, classes and every other student privilege. The school keeps a record that they attended.
- The account and personal notes stay with the person; for a child, with the parent.
- Parent access at university is optional and set by the school.
- Schools have reports, class licences, assigned reading, classes and rules.
- In release 1, teachers upload documents, e-books and links. Video and audio uploads come with the rich media batch.

### Proposed (not agreed)

- A new service, `classroom`, owns levels, classes, enrolments, assigned reading, class materials, school rules and school reports. Schools reuse `library` for registration and the school library, `borrow` for lending, and `store` for class licences.
- A school is a tenant of type `school`; a library is a tenant of type `library`. Both share the tenant model in `library`.
- Soft copies need digital rights, a class licence, or a public-domain or open licence.
- Teachers confirm "I have the right to share this" on every upload; staff can take material down.
- University parent access also needs the student's agreement.
- School admins and teachers must use two-step sign-in.
- Screenshots are blocked where the device allows (Android); protected material carries a light watermark with the reader's name.
- Teachers see progress only on books they assigned.
- School plans are priced per enrolled student, per term or year, in bands.

## Integrations (2026-12-14)

### Decisions (chosen by the project owner)

- Libraries get a public API and webhooks.

### Proposed (not agreed)

- A new service, `integrations`, owns API keys, webhook subscriptions, signed deliveries with retries, and the delivery log.
- Available on the Growth and Network library plans, with rate limits per plan.
- Public API docs are generated from the OpenAPI specs.

## Release plan (2026-12-14)

### Decisions (chosen by the project owner)

- The product ships in batches; release 1 holds the basics, including schools.

| Batch | Contents |
| --- | --- |
| Release 1: Core | Accounts, two-step sign-in, account switcher, staff admin, libraries and membership, print lending, digital reading, notes, offline, search, reviews and ratings, low-data mode, alerts when available, authors publishing, store and payments, one-copy and class licences, schools, families, notifications, accessibility, basic dashboards |
| Batch 2: Community | Book clubs, messages, chapter discussions |
| Batch 3: Money and growth | Pay-per-read and whole-library licences, sponsored memberships, gifting, pre-orders, discount codes, badges and challenges |
| Batch 4: Library and integrations | Room booking, stocktake, kiosk, impact reports, public API and webhooks |
| Batch 5: Rich media | Audiobooks, video books, teacher video and audio, calls, live events, captions |
| Batch 6: Intelligence | Recommendations, translation, text recognition for rare works, automatic similar-text check |
| Later | Referrals, delivery of printed books |

- In release 1, staff check new books by hand. The automatic similar-text check arrives in batch 6.

### Proposed (not agreed)

- Release 1 services: `gateway`, `auth`, `users`, `library`, `membership`, `books`, `authors`, `borrow`, `files`, `reading`, `notes`, `search`, `store`, `inventory`, `payments`, `invoice`, `ledger`, `notification`, `email`, `support`, `audit`, `classroom`, basic `analytics`.

## Pricing (2026-12-14)

### Proposed (not agreed)

Full detail: design doc, tab "2. Pricing and money".

- Library plans by active members: Community (free, up to 300), Starter, Growth, Network. Prices not decided.
- Service fee added on top, paid by the buyer: 10% for authors and the Community plan; 6%, 4% and 3% for Starter, Growth and Network.
- No platform fee on donations or fines; an optional tip on donations.
- E-book licences: one copy, pay per read, whole library; class licences for schools. The service fee applies to licences.
- Seller earnings are held until the refund window ends, then paid weekly.

## Service homes for new features (2026-12-14)

### Proposed (not agreed)

| Feature | Service |
| --- | --- |
| Library plans and active-member count | `library` |
| Licence sales | `store` |
| Licence seats and queues | `borrow` |
| Sponsored memberships | `membership` |
| Reviews and ratings | `books` |
| Alerts when a book is available | `borrow`, sent by `notification` |
| Classes, assigned reading, class materials | `classroom` |
| API keys and webhooks | `integrations` |

## Housekeeping

- Remove "Whether the platform takes a commission" from the open questions under "Tenancy and authors": the 10% is decided.
- Remove the empty "Explicitly open questions" heading under "Purpose, users and revenue".
- `docs/design-brief/` and its PDF are replaced by the shared design doc.

## Pricing decisions (2026-12-20)

### Decisions (chosen by the project owner)

- The service fee drops as a library's plan grows: 10% for authors and the Community plan, 6% Starter, 4% Growth, 3% Network. It is still added on top and paid by the buyer.
- Donations carry no platform fee. Donors can add an optional tip.
- Authors' e-books open under licence types instead of "unlimited by default": one copy, pay per read, whole library, and class licences for schools. A library's own digital books still open with no waiting.

### Explicitly open questions

- The launch country, currency and payment provider

[Bibliotheca documentation →](#doc-readme)