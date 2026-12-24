# GitHub Actions

Template: `assets/ci.yml` (one service). One workflow per service and client, filtered to its folder and to `contracts/`.

## Checks that block merge (`docs/DEPLOYMENT.md`)

Format and lint; unit and integration tests; `buf lint`, `buf breaking` and the OpenAPI diff; migration safety; dependency, static-analysis, secret and image scans; accessibility checks for web clients.

## Rules

- Pin third-party actions to commit SHAs; lint workflows with `zizmor`; top-level `permissions: contents: read`, raised per job only where needed.
- `concurrency` to cancel superseded runs.
- Cache Gradle, Cargo and npm dependencies with the setup actions.
- Integration tests use Testcontainers, so the runner needs Docker; no long-lived service containers needed.
- Images are tagged with the commit SHA, signed (for example cosign keyless with OIDC) and pushed only to our registry.
- Deploys: CI changes the image tag in `deploy/` (a commit or pull request); Argo CD syncs. CI never runs `kubectl apply` against production.
- Cloud credentials through OIDC federation, never long-lived keys.
- Never interpolate `${{ github.event.* }}` values into `run:`; pass them through `env:`.
