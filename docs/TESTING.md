# Testing strategy

Test the rules that matter most where they are cheapest to test, and prove the main journeys end to end. Proposed throughout.

## Layers

| Layer | What it proves | Tools | Runs |
| --- | --- | --- | --- |
| Unit | Domain rules: fees, due dates, licence checks, graduation | JUnit, Vitest, kotlin.test, cargo test, pytest | Every commit |
| Integration | A service with its real database, Kafka and RabbitMQ | Testcontainers | Every pull request |
| Contract | A service matches its OpenAPI spec; consumers match providers; Protobuf compatible | OpenAPI validation, consumer-driven contract tests, `buf breaking` | Every pull request |
| Component (UI) | Screens render each state, are accessible | Testing Library, Compose UI tests, axe | Every pull request |
| End to end | Main journeys across services and clients | Playwright (web), Maestro or platform UI tests (mobile) | On merge to main, in staging |
| Load | Targets in REQUIREMENTS_NON_FUNCTIONAL.md | k6 | Before each release |
| Security | Known vulnerabilities, injection, access control | Static analysis, dependency scans, dynamic scans, penetration test | CI, weekly, yearly |
| Accessibility | WCAG 2.2 AA | axe in CI, manual screen-reader passes | Every pull request, each release |
| Recovery | Backups restore within the RTO | Restore drill | Monthly |

## Must-have tests

### Tenancy and access

- For every endpoint: a person from tenant A gets 404 for tenant B's resources.
- Row-level security on: a query without `app.tenant_id` set returns nothing.
- A teacher can't see progress on books they didn't assign; a parent can't see notes; an author can't see buyers.

### Money

- The fee test vectors in PAYMENTS_AND_LEDGER.md pass in every language that prices.
- Every ledger transaction sums to zero.
- Replaying a payment webhook changes nothing.
- A refund reverses access, the order and the ledger.

### Lending

- Two desks lending the same copy at once: one succeeds, one gets a conflict.
- Renewal refused when someone is waiting.
- A ready reservation expires after the collection window and passes to the next person.

### Schools

- Import with bad rows reports each error and imports the good rows.
- Graduation removes class licence access and keeps notes and the attendance record.
- University parent access stays off until both the school and the student allow it.
- A pupil's QR card stops working once revoked.

### Accounts

- Deletion waits 30 days, can be cancelled, then erases personal data in every service.
- A role needing two-step sign-in can't be used until it is set up.

## Test data

- Generated data only; never copies of production personal data.
- Shared seed scripts (Go, in `scripts/`) create a library, a school with classes, an author with books, and readers with each role.

## Coverage

- Business logic: at least 80% line coverage, and every rule in REQUIREMENTS_FUNCTIONAL.md that has an acceptance line has a test.
- Coverage is a floor, not a goal; mutation testing on `ledger`, `store` and `borrow` rules.

## Definition of done for a feature

- [ ] Unit and integration tests for its rules
- [ ] Contract tests for any API or event it adds
- [ ] UI tests for each state of its screens
- [ ] End-to-end test if it is part of a main journey
- [ ] Accessibility check passed
- [ ] Dashboards and alerts updated
