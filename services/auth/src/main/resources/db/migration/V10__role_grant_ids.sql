-- One row per grant, with users' ID for it. The two role events travel on separate topics, so a
-- grant can arrive after its own end: a row that already ended stays ended.
-- Nothing granted roles before users did (slice 2), so the old table has no rows to keep.
drop table role_grants;
create table role_grants (
  id uuid primary key,
  account_id uuid not null,
  tenant_id uuid not null,
  role text not null check (role ~ '^[a-z][a-z0-9_.]{0,62}$'),
  revoked_at timestamptz
);
create index role_grants_account on role_grants (account_id, tenant_id);
create index role_grants_ended on role_grants (revoked_at) where revoked_at is not null;
