---
name: testing-standards
description: Write, structure, and review automated tests for Bibliotheca — unit, integration (Testcontainers), contract (OpenAPI and buf), component, end-to-end, accessibility and load tests — for Java and Spring Boot services, JavaScript Next.js clients, Kotlin Compose Multiplatform mobile, Rust workers, Python services and Go scripts, including test data, mocking, coverage and CI. Use this skill whenever the user asks to add tests, write test cases, fix failing tests, improve coverage, set up a test framework, or whenever new features or bug fixes are written that should ship with tests.
---

# Testing standards

**Authority:** `docs/TESTING.md` lists the layers, the must-have tests (tenancy, money, lending, schools, accounts) and the definition of done. It wins over this skill. Every acceptance line in `docs/REQUIREMENTS_FUNCTIONAL.md` needs a test.

## Principles

- **Test behaviour, not implementation.** Assert on outputs and side effects users care about, so refactors don't break tests needlessly.
- **Testing pyramid:** many fast unit tests, a solid layer of integration/API tests, a few critical-path E2E tests.
- **Real dependencies where cheap:** Testcontainers with real PostgreSQL, MongoDB, Redis, Kafka and RabbitMQ for integration tests; mock only third parties (payment provider, Resend, SMS, identity checks, push). Never mock another Bibliotheca service's database; stub its API from its contract.
- **Deterministic:** no reliance on wall clock, random values, test order, or network. Inject clocks and ID generators.
- **Every bug fix gets a regression test** that fails before the fix.
- **Match the project:** reuse existing frameworks, helpers, factories, and naming. Read `references/<stack>.md` for defaults.

## What to cover for a feature

1. Happy path
2. Validation errors (missing/invalid fields, boundaries: 0, negative, max length, empty)
3. Not found
4. **Authorisation**: unauthenticated (401), wrong role (403), **other tenant's resource (404)**, and row-level security returns nothing when `app.tenant_id` is not set
5. Conflicts / duplicates
6. Edge cases in business rules (limits, state transitions, concurrency where relevant)
7. Idempotency: the same `Idempotency-Key` twice gives one effect; a replayed event or job changes nothing
8. Privacy: no personal data in logs or events; teachers, parents and authors see only what `docs/SECURITY_AND_PRIVACY.md` allows
9. Money: the fee test vectors in `docs/PAYMENTS_AND_LEDGER.md` pass; every ledger transaction sums to zero

## Naming

- Describe behaviour: `returns 404 when invoice belongs to another tenant`, `TestCreateInvoice_RejectsNegativeAmount`.
- Arrange / Act / Assert sections, one logical assertion focus per test.

## Test data

- Factories/builders (`makeUser({ role: 'admin' })`) over large shared fixtures.
- Each test creates what it needs; clean up via transactions rolled back per test or truncation between tests.
- Never use production data. Shared seed scripts (Go, in `scripts/`) create the standard library, school, author and readers.

## Coverage

- At least 80% line coverage on business logic; a floor, not a goal.
- Mutation testing on `ledger`, `store` and `borrow` rules.

## CI

- Unit tests on every commit; integration, contract, component and accessibility tests on every pull request; end-to-end tests in staging on merge to `main`; k6 load tests before each release.
- Fail the build on test failure; publish coverage report.
- Flaky tests are bugs: quarantine and fix, don't retry forever.

## Stack references

- Java and Spring Boot → `references/java.md`
- JavaScript Next.js clients, end to end and accessibility → `references/frontend-e2e.md`
- Kotlin mobile → `references/kotlin.md`
- Rust, Python and Go → `references/rust-python-go.md`
