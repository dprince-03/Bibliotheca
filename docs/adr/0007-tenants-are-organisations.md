# 0007. Tenants are organisations, with row-level security

- Status: Accepted (tenants as organisations decided 2026-12-14; row-level security proposed)
- Date: 2026-12-14

## Context

Many libraries, schools and authors share the platform. Readers join several of them.

## Decision

- Tenants are organisations only: author organisations, libraries and schools. Readers are users.
- Tenant-owned rows carry `tenant_id`, protected by PostgreSQL row-level security set from the verified token.
- Staff tokens are scoped to one tenant at a time; reader tokens are not.

## Consequences

- A bug in one handler can't leak another tenant's data, because the database refuses it.
- Cross-tenant reader views ("my loans everywhere") need a reader-scoped policy, not a bypass.

## Alternatives considered

- A database per tenant: strong isolation, unmanageable at thousands of tenants.
- Readers as tenants: would turn every person into an organisation; rejected.
