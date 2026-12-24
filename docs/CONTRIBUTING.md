# Contributing

Thank you for helping build Bibliotheca. This guide covers how work moves from an idea to `main`.

## Before you start

1. Read [docs/README.md](README.md) and the doc for the area you are changing.
2. Check [docs/OPEN_QUESTIONS.md](OPEN_QUESTIONS.md). If your change depends on an open question, raise it first.
3. A change that alters a decision needs a new ADR in [`adr/`](adr/README.md).

## Branches and commits

Follow [docs/GIT_WORKFLOW.md](GIT_WORKFLOW.md). In short:

- Branch from `main`: `feat/borrow-renewals`, `fix/store-rounding`, `docs/api-errors`.
- Commit messages use Conventional Commits: `feat(borrow): allow renewals when no reservation exists`.
- One logical change per pull request.

## Pull requests

Every pull request:

- [ ] Describes what changed and why, and links the issue
- [ ] Touches one service or client, unless it is a contract change
- [ ] Updates `contracts/` first if an API, event or job changes, and passes `buf lint` and `buf breaking`
- [ ] Adds or updates tests ([docs/TESTING.md](TESTING.md))
- [ ] Adds a migration for any schema change, safe to run with the old code still live
- [ ] Updates docs and `CHANGELOG.md`
- [ ] Has no secrets, no personal data in logs, no TypeScript
- [ ] Passes CI

At least one reviewer approves. Changes to `auth`, `payments`, `ledger`, `audit`, `classroom` or children's data need a second reviewer.

## Code style

See [docs/CODING_STANDARDS.md](CODING_STANDARDS.md). Formatters and linters run in CI; run them locally first.

## Reporting bugs

Open an issue with: what you did, what you expected, what happened, and the trace ID if there is one. Never paste personal data or tokens.

## Security issues

Do not open a public issue. Follow [SECURITY.md](../SECURITY.md).
