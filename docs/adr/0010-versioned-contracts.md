# 0010. Versioned contracts: OpenAPI and Protobuf

- Status: Accepted (versioning and OpenAPI decided; Protobuf and buf proposed)
- Date: 2026-12-14

## Context

Services are written in several languages and deployed independently. Breaking a contract silently would break other services.

## Decision

- REST: OpenAPI 3.1, version in the path (`/v1`).
- Events and jobs: Protobuf in `contracts/proto/`, version in the name and package.
- CI runs `buf lint`, `buf breaking` and an OpenAPI diff; a breaking change without a new version fails.
- Old versions live at least 6 months after a new one ships.

## Consequences

- Clients and stubs are generated for every language.
- Contract changes are their own pull requests, merged first.

## Alternatives considered

- JSON Schema for events: weaker tooling for breaking-change checks.
