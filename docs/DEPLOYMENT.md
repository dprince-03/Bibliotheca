# Deployment

How code goes from a pull request to production. Proposed unless marked.

## Pipeline per service

```mermaid
flowchart LR
  pr[Pull request] --> ci[CI: lint, test, contract checks, security scans, build image]
  ci --> preview[Preview environment]
  preview --> merge[Merge to main]
  merge --> stg[Deploy to staging\nArgo CD syncs]
  stg --> checks[Smoke tests, migrations check]
  checks --> prod[Promote to production\ncanary 10% then 100%]
```

- CI runs only for folders that changed (path filters), so one service's change doesn't rebuild the world.
- Every image is tagged with the Git commit SHA, signed, and scanned.
- Deploys are GitOps: CI updates the image tag in `deploy/`; Argo CD applies it.
- Production promotion needs the owner's approval in release 1.
- Before staging exists, the local kind cluster is the deploy check: CI builds it, deploys every built service with the same Helm chart, and runs the smoke test (`deploy/local/README.md`, `.github/workflows/local-cluster.yml`).

## CI checks

| Check | Blocks merge |
| --- | --- |
| Formatting and lint (per language) | Yes |
| Unit and integration tests | Yes |
| Contract checks: `buf lint`, `buf breaking`, OpenAPI diff | Yes |
| Migration safety (new migration runs on a copy of the previous schema) | Yes |
| Dependency vulnerability scan (critical or high) | Yes |
| Static analysis for security | Yes |
| Secrets scan | Yes |
| Accessibility checks (web clients) | Yes |
| Image scan | Yes |

## Releases

- **Services:** continuous delivery; each merge can deploy. Semantic versions only for contracts, not services.
- **Web app and marketing site:** deploy on merge, like services.
- **Desktop app:** versioned releases with signed installers and auto-update (Tauri updater).
- **Mobile app:** versioned store releases every two weeks; staged rollout (10%, 50%, 100%); a remote config kill switch for risky features.
- **Breaking API changes** follow the versioning and deprecation rules in [API.md](API.md).

## Database migrations

- Run as a Kubernetes job before the new version starts.
- Expand then contract: add new columns or tables first, deploy code that uses both, backfill, then remove the old in a later release.
- Never rename or drop in the same release that stops using a column.

## Rollback

- Services: Argo CD rolls back to the previous image; migrations are backward-compatible, so no database rollback is needed.
- Mobile: turn off the feature with the kill switch; ship a fix.
- Data mistakes: restore from point-in-time recovery into a side database and copy back the affected rows.

## Feature flags

- Flags for every unfinished or risky feature, read from a small flag service or config, per tenant and per percentage of users.
- Remove a flag within two releases of full rollout.

## Secrets

- Stored in a secrets manager; injected at runtime; rotated on a schedule and on staff departure.
- `.env.example` in each service lists every variable with dummy values.
