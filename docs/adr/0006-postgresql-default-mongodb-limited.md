# 0006. PostgreSQL by default, MongoDB for a few services

- Status: Accepted (both chosen by the owner; `books` on PostgreSQL decided 2026-12-11; the service split is proposed)
- Date: 2026-12-14

## Context

Most data has strict rules (approvals, rights, money, tenancy). Some data is high-volume and document-shaped (reading progress, notes, messages).

## Decision

PostgreSQL for every service except `chat`, `notes`, `reading`, `notification` and `recommendations`, which use MongoDB. PostGIS in `library` for "near me".

## Consequences

- Row-level security and transactions where rules matter.
- Two database technologies to back up and operate.

## Alternatives considered

- MongoDB for `books` (earlier proposal): rejected because approvals, rights and library isolation need strict rules.
