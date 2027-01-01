# The local cluster

Runs the built services on your machine in a kind cluster, with the same Helm chart as staging and production. Local only: nothing here is used in a real environment.

## Run it

Needs Docker, OpenTofu (or Terraform, with `TF=terraform`), kind, kubectl, Helm and Go.

```sh
make -C infra local APPROVE=yes   # the cluster (about 1 minute)
make -C deploy local-up           # dependencies, tracing, stand-ins, then every built service
make -C deploy local-smoke        # slice 0, end to end
make -C infra local-down APPROVE=yes   # delete it all when you are done
```

The cluster uses a few GB of memory while it runs. Delete it when you stop working: `local-up` builds it all again in a few minutes, but it does not keep data.

After changing a service: `make -C deploy local-images LOCAL_SERVICES=audit` and `make -C deploy local SERVICE=audit`.

## On your machine

Bound to 127.0.0.1 only.

| Address | What |
| --- | --- |
| http://localhost:8080 | The gateway |
| http://localhost:8081 | The admin gateway, for platform staff |
| http://localhost:3300 | Grafana, with Tempo for traces (Explore). No sign-in. Port 3000 and up are left to the web clients |
| 127.0.0.1:9094 | Kafka, for local tools such as `scripts/cmd/smoke` |

## In the cluster

| Namespace | Holds |
| --- | --- |
| `bibliotheca` | The services, installed with `deploy/charts/service`, and two stand-ins: `auth-dev` (see below) and the gateway's rate-limit service |
| `platform` | PostgreSQL 18, MongoDB 8, Redis 8, Kafka 4 and RabbitMQ 4: one of each, from the official images (`platform/`) |
| `observability` | The OpenTelemetry Collector (`deploy/otel/collector.yaml` plus `collector-local.yaml`), Tempo and Grafana |

- **Databases:** one PostgreSQL server, with a database and role for each service (`databases` in `up.sh`). A service still owns its database and never reads another's.
- **Secrets:** `up.sh` makes random passwords as Kubernetes Secrets the first time and keeps them. None is written to a file or to Git.
- **Tokens:** until `auth` exists (slice 1), `auth-dev` serves a key set at `http://auth:8080/v1/jwks`. The key is made by `scripts/cmd/devauth` in `deploy/local/.dev/`, which Git ignores. Make a token with `cd scripts && go run ./cmd/devauth token -roles audit.read -tenant 00000000-0000-7000-8000-000000000001`.
- **Images:** built on your machine (`make image` in each service) and loaded into kind; nothing is pulled from a registry.

## What the smoke test checks

`scripts/cmd/smoke`, slice 0's "done when" (docs/BUILD_PLAN.md):

1. The admin gateway lets platform staff reach `audit`, and no one else. The public gateway has no such path.
2. An `audit.action.recorded.v1` event sent to Kafka can be read back through the admin gateway with a staff token, with its trace ID kept.
3. One trace covers the admin gateway and `audit`, and none of its spans carries a caller's address, user agent or query string.

CI runs the same steps on pull requests that change what the cluster deploys (`.github/workflows/local-cluster.yml`).

## Adding a service

1. Add it to `LOCAL_SERVICES` in `deploy/Makefile`, and to `databases` in `up.sh` if it uses PostgreSQL.
2. Put its local settings in `deploy/environments/local/services/<name>.yaml`: the `image.repository` `bibliotheca/<name>`, and its connection settings as `env`. Secrets stay in `<name>-secrets`.
3. Add its folder to the paths in `.github/workflows/local-cluster.yml`.
