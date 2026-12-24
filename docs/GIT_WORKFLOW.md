# Git workflow

Trunk-based development on one monorepo. Proposed.

## Branches

- `main` is always deployable and protected: no direct pushes, CI must pass, at least one approval.
- Short-lived branches from `main`, merged within a few days:

| Prefix | Use | Example |
| --- | --- | --- |
| `feat/` | New behaviour | `feat/borrow-renewals` |
| `fix/` | Bug fix | `fix/store-fee-rounding` |
| `docs/` | Documentation | `docs/api-errors` |
| `chore/` | Tooling, dependencies | `chore/upgrade-spring` |
| `contract/` | Contract-only change | `contract/borrow-v1-renewal-field` |

## Commits: Conventional Commits

```
<type>(<scope>): <summary in the imperative, under 72 characters>

<why the change was needed, if not obvious>

Refs: #123
```

- Types: `feat`, `fix`, `docs`, `refactor`, `test`, `chore`, `perf`, `build`, `ci`.
- Scope: the service or client folder name (`borrow`, `web`, `contracts`).
- A breaking contract change adds `!` and a `BREAKING CHANGE:` footer.

## Pull requests

- Squash merge; the pull request title becomes the commit message, so it follows the format above.
- Use the checklist in CONTRIBUTING.md.
- `CODEOWNERS` routes reviews to the owners of each service.

## Tags and versions

- Services deploy from commits; no service version numbers.
- Contracts carry versions in their names (`v1`, `v2`).
- Desktop and mobile apps use semantic versions: `desktop-v1.4.0`, `mobile-v1.4.0`.

## Changelog

Every merged pull request that changes behaviour, contracts or docs adds a line under today's date in `docs/CHANGELOG.md`.
