# deploy

How services run in Kubernetes. GitOps: CI writes an image tag here, Argo CD applies it (docs/DEPLOYMENT.md). Provider-neutral: nothing here names a cloud.

| Folder | Holds |
| --- | --- |
| `charts/service/` | The one Helm chart every service uses: deployment, service, probes, autoscaling, disruption budget, network policy |
| `services/<name>/values.yaml` | What is specific to a service: its name and image |
| `environments/<env>/values.yaml` | What is specific to an environment: replicas, autoscaling |
| `environments/<env>/services/<name>.yaml` | The image tag deployed there; CI writes it |
| `argocd/` | The Argo CD project, and one ApplicationSet per environment |
| `otel/collector.yaml` | The OpenTelemetry Collector configuration |

Values apply in that order; later files win.

## Run it

- `make lint`: lint and render the chart for every service in every environment
- `make local SERVICE=borrow`: install one service into the local kind cluster from `infra/environments/local`

## Not done yet

- The repository URL in `argocd/` and the image registry in `services/*/values.yaml` (`OWNER` placeholders).
- Secrets: the chart reads a Secret named `<service>-secrets`; the secrets manager that creates it is not chosen.
- Canary releases (10%, then 100%) need Argo Rollouts or similar.
- The migration job that runs before a new version (docs/DEPLOYMENT.md). Spring services run Flyway at start-up until then.
- Shared infrastructure charts: PostgreSQL, MongoDB, Redis, Kafka, RabbitMQ, object storage, the collector, ingress. Managed services or operators depend on the provider.
