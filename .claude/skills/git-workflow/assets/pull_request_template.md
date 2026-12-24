## What and why
<!-- What does this change and why? Link the issue and the requirement IDs (for example LEN-05). -->

## How
<!-- Key decisions and trade-offs. -->

## Screenshots
<!-- UI changes only: light and dark, phone and desktop, each state. -->

## Checklist (docs/CONTRIBUTING.md)
- [ ] Touches one service or client, unless it is a contract change
- [ ] `contracts/` updated first if an API, event or job changed; `buf lint`, `buf breaking` and the OpenAPI diff pass
- [ ] Tests added or updated (docs/TESTING.md), including another tenant getting 404
- [ ] Migration safe with the old code still running (expand, then contract)
- [ ] New env vars in `.env.example` with dummy values
- [ ] No secrets, no personal data in logs or events, no TypeScript
- [ ] Accessibility checked (WCAG 2.2 AA) for UI changes
- [ ] Docs and `docs/CHANGELOG.md` updated
- [ ] Second reviewer requested if it touches auth, payments, ledger, audit, classroom or children's data
