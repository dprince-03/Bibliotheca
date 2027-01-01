-- Who works where, and as what (LIB-07, ACC-09). auth keeps a copy of the open ones for tokens.
-- Tenant-owned rows, so row-level security (CLAUDE.md rule 4): a tenant's own staff see them, and
-- each person sees their own in every tenant.
create function app_tenant() returns uuid language sql stable
  return nullif(current_setting('app.tenant_id', true), '')::uuid;
create function app_account() returns uuid language sql stable
  return nullif(current_setting('app.account_id', true), '')::uuid;

create table role_grants (
  id uuid primary key,
  tenant_id uuid not null,
  account_id uuid not null references accounts (id),
  role text not null check (role ~ '^[a-z][a-z0-9_.]{0,62}$'),
  granted_at timestamptz not null,
  granted_by uuid, -- empty when an approval, an invitation or the first set-up gave it
  revoked_at timestamptz,
  revoked_by uuid,
  check ((revoked_at is null) = (revoked_by is null))
);

create unique index role_grants_open on role_grants (tenant_id, account_id, role)
  where revoked_at is null;
create index role_grants_account on role_grants (account_id);
create index role_grants_page on role_grants (tenant_id, id) where revoked_at is null;

alter table role_grants enable row level security;
alter table role_grants force row level security;
create policy role_grants_tenant on role_grants
  using (tenant_id = app_tenant()) with check (tenant_id = app_tenant());
-- Never for insert: nobody gives themselves a role.
create policy role_grants_own on role_grants for select using (account_id = app_account());
create policy role_grants_erase on role_grants for delete using (account_id = app_account());
