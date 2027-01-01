# deploy

How services run in Kubernetes. GitOps: CI writes an image tag here, Argo CD applies it (docs/DEPLOYMENT.md). Provider-neutral: nothing here names a cloud.

| Folder | Holds |
| --- | --- |
| `charts/service/` | The one Helm chart every service uses: deployment, service, probes, autoscaling, disruption budget, network policy |
| `services/<name>/values.yaml` | What is specific to a service: its name and image |
| `environments/<env>/values.yaml` | What is specific to an environment: replicas, autoscaling |
| `environments/<env>/services/<name>.yaml` | The image tag deployed there; CI writes it |
| `argocd/` | The Argo CD project, and one ApplicationSet per environment |
| `otel/collector.yaml` | The OpenTelemetry Collector configuration; `collector-local.yaml` adds Tempo for the local cluster |
| `services/gateway-admin/` | The admin gateway: `gateway`'s image with other arguments, and the list of addresses it lets in |
| `local/` | The local cluster: dependencies, tracing and stand-ins (`local/README.md`) |

Values apply in that order; later files win.

## Run it

- `make lint`: lint and render the chart for every service in every environment
- `make local-up`, `make local-smoke`: the whole local cluster and its end-to-end check (`local/README.md`)
- `make local SERVICE=audit`: install or update one service on the local cluster

## Not done yet

- The repository URL in `argocd/` and the image registry in `services/*/values.yaml` (`OWNER` placeholders).
- Secrets: the chart reads a Secret named `<service>-secrets`; the secrets manager that creates it is not chosen.
- Canary releases (10%, then 100%) need Argo Rollouts or similar.
- The migration job that runs before a new version (docs/DEPLOYMENT.md). Spring services run Flyway at start-up until then.
- Shared infrastructure for staging and production: PostgreSQL, MongoDB, Redis, Kafka, RabbitMQ, object storage, the collector, ingress. Managed services or operators depend on the provider. The local cluster uses plain manifests (`local/`).
- Object storage on the local cluster: SeaweedFS, with `files` in slice 2.
