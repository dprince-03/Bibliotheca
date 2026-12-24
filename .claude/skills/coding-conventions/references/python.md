# Python (recommendations, translations)

Source of truth: `docs/CODING_STANDARDS.md` (Python) and `docs/SERVICES.md`. Both services ship in batch 6.

## Style

- Latest supported Python 3. One `pyproject.toml` per service, with locked dependencies.
- Type hints everywhere, checked by a type checker in CI.
- Ruff for formatting and linting. Tests with pytest.
- Same service rules as everywhere: own database, contracts only, versioned APIs and events, outbox and idempotent consumers, OpenTelemetry SDK.

## Rules for these services

- `recommendations` gives a reason with every suggestion, uses only the reader's own libraries, and labels paid placements.
- `translations` only translates with the rights holder's permission, unless the work is public domain or openly licensed.
- No personal data in training data, features logged for debugging, or model artefacts. Children's data follows `docs/SECURITY_AND_PRIVACY.md`.
