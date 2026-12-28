# infra

Infrastructure as code with OpenTofu (Terraform works too). Provider-neutral for now: only the local cluster is real.

| Folder | Holds |
| --- | --- |
| `environments/local/` | A kind cluster in Docker for trying `deploy/` |
| `environments/staging/`, `environments/production/` | Empty until the cloud provider is chosen |
| `modules/` | Placeholders: network, cluster, database, object storage, DNS |

## Run it

Needs OpenTofu 1.8+ (or set `TF=terraform`) and Docker.

- `make local`: create the local cluster; `make local-down` removes it. `APPROVE=yes` skips the prompt; `TF=terraform` uses Terraform
- What runs on it, and its ports on this machine (8080, 3300, 9094): `deploy/local/README.md`
- `make lint`: `fmt -check` and `validate` everywhere

## Rules

- No secrets in `.tf` files or `*.tfvars` (ignored by Git; commit `*.tfvars.example`).
- Remote state with locking for staging and production.
