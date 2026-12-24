# PostgreSQL Notes

_Current major: PostgreSQL 18 (Sept 2025). Notable for app developers: native `uuidv7()`, asynchronous I/O (faster sequential scans/vacuum), virtual generated columns (now the default for `GENERATED ... AS`), `OLD`/`NEW` in `RETURNING`, OAuth authentication, and faster major upgrades (pg_upgrade keeps planner statistics). Managed providers lag — check what yours supports._

## Row-Level Security for multi-tenancy
```sql
ALTER TABLE invoices ENABLE ROW LEVEL SECURITY;
ALTER TABLE invoices FORCE ROW LEVEL SECURITY;
CREATE POLICY tenant_isolation ON invoices
  USING (tenant_id = current_setting('app.tenant_id')::uuid);
-- app sets per transaction: SET LOCAL app.tenant_id = '<uuid>';
```
- App role must not be table owner or superuser (owners bypass RLS unless FORCE).

### Bibliotheca policies (proposed in `docs/DATA_MODEL.md`)

```sql
alter table loans enable row level security;
alter table loans force row level security;

-- Staff tokens are scoped to one tenant.
create policy tenant_isolation on loans
  using (tenant_id = current_setting('app.tenant_id', true)::uuid);

-- Reader tokens carry no tenant: a reader sees their own rows in every library.
create policy own_rows on loans
  using (account_id = current_setting('app.account_id', true)::uuid);
```

- `current_setting(..., true)` returns null when the setting is missing, so a query with no tenant or account set returns nothing instead of raising an error. `docs/TESTING.md` requires a test for this.
- Set both per transaction from the verified token (`set local`), never from request input. Never turn row-level security off to serve a cross-tenant request.

## updated_at trigger
```sql
CREATE OR REPLACE FUNCTION set_updated_at() RETURNS trigger AS $$
BEGIN NEW.updated_at = now(); RETURN NEW; END; $$ LANGUAGE plpgsql;
CREATE TRIGGER trg_invoices_updated_at BEFORE UPDATE ON invoices
  FOR EACH ROW EXECUTE FUNCTION set_updated_at();
```

## Roles
- `app_rw` (DML only), `app_migrator` (DDL), `app_ro` (read replicas/analytics). No app connection as `postgres`.

## Useful checks
- Unused indexes: `pg_stat_user_indexes WHERE idx_scan = 0`.
- Slow queries: enable `pg_stat_statements`.
- Bloat and vacuum: monitor autovacuum on high-churn tables.

## Backups
- PITR via WAL archiving (managed: RDS automated backups / Render PITR); test restores quarterly.

## Extensions commonly useful
- `pgcrypto` / `uuid-ossp` (UUIDs), `citext` (case-insensitive email), `pg_trgm` (fuzzy search), `pgaudit`.
