# Kubernetes, Helm, Argo CD and Envoy

Source of truth: `docs/CLOUD_INFRASTRUCTURE.md` and `docs/DEPLOYMENT.md`. Most of this is proposed.

## Cluster layout

- Namespaces per domain group: core, money, comms, platform, workers, data, observability.
- Production: every service at least 2 replicas spread across nodes and zones, requests and limits, liveness and readiness probes, a pod disruption budget.
- Autoscaling on CPU; workers on RabbitMQ queue depth (for example with KEDA).
- Network policies deny all by default; allow only the connections each service needs.
- Mutual TLS between services (a service mesh such as Linkerd, or SPIFFE certificates).
- Only signed images from our registry run (admission policy).

## Helm

- One chart per service, or a shared chart with values per service (decide once).
- Values per environment in `deploy/`: `values-preview.yaml`, `values-staging.yaml`, `values-production.yaml`.
- The Flyway migration is a `Job` run before the rollout (Argo CD `PreSync` hook).
- Config through environment variables; secrets from the secrets manager, never in values files.

## Argo CD

- One Application per service per environment, pointing at `deploy/`.
- Production sync needs the owner's approval in release 1; canary 10% then 100% (for example with Argo Rollouts).
- Rollback: sync to the previous image tag.

## Envoy gateway

- `services/gateway/` is Envoy configuration (proposed): routing by resource to the owning service, JWT validation from the `auth` JWKS endpoint, CORS, Redis-backed rate limits per account and per tenant, and the start of every trace (it ignores `traceparent` from public clients).
- The staff admin uses a separate admin gateway on its own domain, behind an IP allowlist or VPN.

## Stateful systems

- PostgreSQL per service through an operator (such as CloudNativePG), MongoDB replica sets, Redis with Sentinel, Kafka in KRaft mode with 3 brokers, RabbitMQ 3-node cluster with quorum queues, SeaweedFS or Ceph RGW (not MinIO).
- If the chosen cloud offers managed PostgreSQL, Kafka or object storage, prefer them for release 1; services don't change.
