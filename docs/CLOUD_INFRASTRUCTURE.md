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

- [ ] Region in or near the launch country, and any data residency rule met
- [ ] Managed Kubernetes and PostgreSQL available
- [ ] Egress pricing (books and media are download-heavy)
- [ ] CDN presence near readers
- [ ] Support and billing in the owner's currency
