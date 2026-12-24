---
name: devops-deployment
description: Containerise, configure and deploy Bibliotheca — multi-stage Dockerfiles for Java, Rust and Next.js, Docker Compose for local development, path-filtered GitHub Actions CI, signed images, Helm charts and values per environment, Argo CD GitOps, canary releases, Kubernetes probes, autoscaling and network policies, the Envoy gateway, secrets, Flyway migration jobs and rollbacks. Use this skill whenever the user asks to dockerise, deploy, set up CI/CD, write a pipeline, Helm chart or manifest, configure the gateway, domains or TLS, or troubleshoot a build or deployment.
---

# DevOps and deployment

**Authority:** `docs/DEPLOYMENT.md`, `docs/CLOUD_INFRASTRUCTURE.md` and `docs/OBSERVABILITY.md` win over this skill. The cloud provider is not chosen yet (open question 16), so nothing here may depend on one provider's services.

**Planning phase:** `deploy/`, `infra/`, `services/` and `clients/` are blocked until the owner lifts the block. Until then, give designs and templates in the answer or in `docs/`.

## Where things go

| Folder | Holds |
| --- | --- |
| `services/<name>/Dockerfile`, `.env.example`, `Makefile` | Per service: image, dummy env vars, `make dev`, `make test`, `make lint`, `make build` |
| `.github/workflows/` | One workflow per service and client, path-filtered |
| `deploy/` | Helm charts and values per environment, Argo CD application definitions (proposed) |
| `infra/` | OpenTofu or Terraform: networks, clusters, DNS, CDN, buckets, secrets stores (proposed) |

## References and templates

- Docker and local Compose → `references/docker.md`, `assets/Dockerfile.java`, `assets/Dockerfile.rust`, `assets/Dockerfile.nextjs`, `assets/docker-compose.dev.yml`
- GitHub Actions → `references/github-actions.md`, `assets/ci.yml`
- Kubernetes, Helm, Argo CD, Envoy → `references/kubernetes.md`

## Principles

- **Build once, deploy many:** one image per commit, tagged with the Git SHA, signed and scanned, promoted from staging to production unchanged.
- **GitOps:** CI updates the image tag in `deploy/`; Argo CD applies it. No hand edits in a cluster.
- **Environments:** local (Compose, seed data), preview per pull request, staging (generated data, never real personal data), production. Each has its own credentials and domains.
- **Probes:** `/healthz` (liveness) and `/readyz` (readiness: database and brokers reachable).
- **Migrations:** Flyway runs as a Kubernetes job before the new version starts. Expand, then contract, so the old version keeps working (see `database-migrations`).
- **Releases:** services and the web and marketing apps deploy on merge; production is a canary (10%, then 100%) with the owner's approval in release 1. Desktop and mobile ship versioned releases.
- **Rollback:** Argo CD rolls back to the previous image; no database rollback is needed because migrations are backward compatible.
- **Secrets:** a secrets manager (Kubernetes secrets sealed with SOPS, or External Secrets; proposed), injected at runtime, never in images, Git or logs.
- **Graceful shutdown:** handle SIGTERM, stop taking requests, finish in-flight work, and for consumers commit offsets or acknowledge only after the work is done.
- **Observability from the first deploy:** OpenTelemetry to the Collector, dashboards and burn-rate alerts for the service's objectives.

## Deliverable checklist (from `docs/SERVICES.md`)

- [ ] Multi-stage Dockerfile, non-root, pinned base image, `.dockerignore`
- [ ] `.env.example` with every variable and dummy values
- [ ] `/healthz`, `/readyz` and metrics endpoints; probes configured
- [ ] Helm values per environment: 2+ replicas in production, requests and limits, pod disruption budget, autoscaling
- [ ] Network policy: deny by default, allow only needed connections
- [ ] Migration job ordered before rollout
- [ ] CI: lint, tests, contract checks, migration safety, dependency, secret and image scans
- [ ] Dashboards, alerts and a runbook in `docs/runbooks/`
- [ ] Rollback steps written
