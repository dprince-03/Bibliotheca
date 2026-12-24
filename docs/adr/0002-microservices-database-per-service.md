# 0002. Microservices with a database per service

- Status: Accepted (owner's decision, 2026-12-10)
- Date: 2026-12-14

## Context

The product spans lending, commerce, schools, media and machine learning, with very different load and failure patterns. The owner wants independent systems from the start.

## Decision

Build Bibliotheca as microservices. Each service owns its database; no service reads another's. Services talk only through contracts in `contracts/`.

## Consequences

- Each service deploys, scales and fails on its own.
- Cross-service workflows need events, outboxes, idempotent consumers and sagas.
- More operational work: about 23 services in release 1, each with its own database, pipeline, dashboards and runbook.
- Reporting across services is built from events (`analytics`), not joins.

## Alternatives considered

- A modular monolith with the same module boundaries, split later: much less operational work early. Rejected by the owner in favour of microservices from the start.
