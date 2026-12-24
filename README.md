# Bibliotheca

Bibliotheca brings the library closer to people. It connects **readers, authors, libraries and schools** in one platform, and opens up books people can't easily reach because of distance, rarity, cost or disability.

"Bibliotheca" is a working name.

## Status

Planning. No application code has been written yet. Design is with an outside designer; engineering docs are in [`docs/`](docs/README.md).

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

33 microservices in `services/`, each with its own database. Java and Spring Boot by default, Rust for heavy workers, Python for machine learning. Services talk over versioned REST, Kafka events and RabbitMQ jobs, defined in `contracts/`. See [Architecture](docs/ARCHITECTURE.md).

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

See [Project structure](docs/PROJECT_STRUCTURE.md) for the full map.

## Where to start

| You are | Read |
| --- | --- |
| New to the project | [docs/README.md](docs/README.md), then [Functional requirements](docs/REQUIREMENTS_FUNCTIONAL.md) |
| Building a service | [Architecture](docs/ARCHITECTURE.md), [Services](docs/SERVICES.md), [Data model](docs/DATA_MODEL.md), [API](docs/API.md) |
| Building a client | [Clients](docs/CLIENTS.md), [Design system](docs/DESIGN_SYSTEM.md) |
| Running it | [Cloud infrastructure](docs/CLOUD_INFRASTRUCTURE.md), [Deployment](docs/DEPLOYMENT.md), [Runbooks](docs/runbooks/README.md) |
| An AI agent | [CLAUDE.md](CLAUDE.md) |

## Contributing and security

- How to contribute: [docs/CONTRIBUTING.md](docs/CONTRIBUTING.md)
- How to report a vulnerability: [SECURITY.md](SECURITY.md)
- What changed: [docs/CHANGELOG.md](docs/CHANGELOG.md)
