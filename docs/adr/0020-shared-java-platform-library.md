# 0020. A shared Java platform library

- Status: Accepted
- Date: 2026-12-25

## Context

Every Java service needs the same plumbing: the outbox relay, an event consumer that skips repeats, problem details errors, the token check, and the tenant context that row-level security reads. There are 29 Java services. A copy in each would drift, and a fix to the token check would need 29 changes.

## Decision

A small shared Java library in `services/platform/`, with a version number. Services pin the version they use, so one service can move to a new version without the others.

It holds plumbing only: no business rules, no domain types and no contract messages. Contracts stay language-neutral in `contracts/` (ADR 0010).

How it is published is proposed: to GitHub Packages, where each service's Gradle build reads it.

## Consequences

- One place to fix the token check, the outbox and the error format.
- A change to the library is a release: it gets a new version, and services upgrade on their own branches.
- `services/platform/` is a library, not a service: it has no database, deployment or gateway route.
- The rule "each service owns its database" is unchanged; the library never connects services to each other.
- Rust and Python services do not use it; they follow the same rules in their own code.

## Alternatives considered

- A copy in each service: no coupling, but 29 copies of security-critical code that drift.
- Spring Boot's own features only: they cover parts (problem details, resource server) but not the outbox, repeat-skipping consumer or tenant context.
- Building the library from source inside each service (a Gradle composite build): no versions, so every service is forced onto every change at once.
