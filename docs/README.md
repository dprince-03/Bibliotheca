# Bibliotheca documentation

Everything the development team needs. Start with the product, then the area you are working on. Rules are labelled **decided**, **proposed** or **not decided**; when a doc and the owner disagree, the owner wins and the doc is updated.

The **design** (every screen, the design system, visual direction) is in the shared design doc: [Bibliotheca design brief](https://claude.ai/artifact/4YS1FPsjEBFspaZLo88Q8y).

## Product

| Doc | Covers |
| --- | --- |
| [REQUIREMENTS_FUNCTIONAL.md](REQUIREMENTS_FUNCTIONAL.md) | Every feature, by area and release, with IDs |
| [REQUIREMENTS_NON_FUNCTIONAL.md](REQUIREMENTS_NON_FUNCTIONAL.md) | Performance, availability, security, privacy, accessibility, retention targets |
| [PAYMENTS_AND_LEDGER.md](PAYMENTS_AND_LEDGER.md) | Pricing rules in code, checkout, refunds, payouts, ledger |
| [ROADMAP.md](ROADMAP.md) | Release batches and the release 1 build order |
| [BUILD_PLAN.md](BUILD_PLAN.md) | What each slice builds in each service, one branch per row |
| [OPEN_QUESTIONS.md](OPEN_QUESTIONS.md) | What is not decided yet |
| [GLOSSARY.md](GLOSSARY.md) | Words and their meaning in code |

## Architecture

| Doc | Covers |
| --- | --- |
| [ARCHITECTURE.md](ARCHITECTURE.md) | The system map: context, containers, tenancy, data stores, communication |
| [APP_FLOW.md](APP_FLOW.md) | The flow of the whole application |
| [workflows/](workflows/README.md) | One workflow file for each API, call by call; built and planned are marked |
| [SYSTEM_DESIGN.md](SYSTEM_DESIGN.md) | How the main flows work across services |
| [SERVICES.md](SERVICES.md) | Every service: what it owns, its store, language, release, APIs and events |
| [SYSTEMS.md](SYSTEMS.md) | What we build and what we use (open source and third parties) |
| [DATA_MODEL.md](DATA_MODEL.md) | Data conventions and main tables per service |
| [API.md](API.md) | REST rules: versions, errors, pagination, idempotency, auth |
| [EVENTS_AND_JOBS.md](EVENTS_AND_JOBS.md) | Kafka events and RabbitMQ jobs |
| [SECURITY_AND_PRIVACY.md](SECURITY_AND_PRIVACY.md) | Sign-in, access, children, copy protection, threat model |
| [adr/](adr/README.md) | Decision records |

## Clients and design

| Doc | Covers |
| --- | --- |
| [CLIENTS.md](CLIENTS.md) | Marketing site, web, desktop, mobile and staff admin |
| [DESIGN_SYSTEM.md](DESIGN_SYSTEM.md) | Tokens, themes, components and accessibility in code |
| [SEO_AEO.md](SEO_AEO.md) | Being found by search and answer engines |

## Building and running

| Doc | Covers |
| --- | --- |
| [PROJECT_STRUCTURE.md](PROJECT_STRUCTURE.md) | The repo map |
| [CODING_STANDARDS.md](CODING_STANDARDS.md) | Rules per language |
| [TESTING.md](TESTING.md) | Test layers and must-have tests |
| [GIT_WORKFLOW.md](GIT_WORKFLOW.md) | Branches, commits, pull requests |
| [CLOUD_INFRASTRUCTURE.md](CLOUD_INFRASTRUCTURE.md) | Environments, Kubernetes, data services, backups |
| [DEPLOYMENT.md](DEPLOYMENT.md) | CI/CD, releases, migrations, rollback |
| [OBSERVABILITY.md](OBSERVABILITY.md) | Traces, metrics, logs, objectives, alerts |
| [runbooks/](runbooks/README.md) | Operating guides |

## History

`plan.md` is the planning log, with decisions in the order they were made. These docs are the current state; where they differ, these docs win.
