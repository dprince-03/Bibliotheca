# 0001. Record architecture decisions

- Status: Accepted
- Date: 2026-12-14

## Context

Many decisions were made quickly during planning and live in `plan.md` in date order. New developers need to know why, not only what.

## Decision

Record every significant decision as a short ADR in `docs/adr/`. `plan.md` stays as the planning log.

## Consequences

- Changing a decision means writing a new ADR that supersedes the old one.
- Reviews of architectural pull requests check for an ADR.

## Alternatives considered

- Only `plan.md`: hard to find the reasons for one decision later.
