# 0009. Schools built on library tenancy plus a `classroom` service

- Status: Proposed
- Date: 2026-12-14

## Context

Schools are a standalone account type in release 1 (decided). They need registration, a school library, lending and licences, which libraries already have, plus classes, teachers, assignments and graduation, which they don't.

## Decision

- A school is a tenant of type `school` in `library`, reusing registration, verification, plans and the school library.
- A new `classroom` service owns levels, classes, enrolments, assignments, materials, school rules, transfers, graduation and school reports.
- Class licences are sold by `store` and enforced by `borrow`.

## Consequences

- Most school features reuse tested library code.
- `classroom` must stay the only owner of class data; other services use its events.

## Alternatives considered

- A separate `schools` service duplicating registration and the library: more code, two ways to do the same thing.
