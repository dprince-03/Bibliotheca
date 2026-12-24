# infra

Infrastructure as code with OpenTofu (Terraform works too). Provider-neutral for now: only the local cluster is real.

| Folder | Holds |
| --- | --- |
| `environments/local/` | A kind cluster in Docker for trying `deploy/` |
| `environments/staging/`, `environments/production/` | Empty until the cloud provider is chosen |
| `modules/` | Placeholders: network, cluster, database, object storage, DNS |

## Run it

Needs OpenTofu 1.8+ (or set `TF=terraform`) and Docker.

- `make local`: create the local cluster; `make local-down` removes it
- `make lint`: `fmt -check` and `validate` everywhere

## Rules

- No secrets in `.tf` files or `*.tfvars` (ignored by Git; commit `*.tfvars.example`).
- Remote state with locking for staging and production.
