-- auth's copy of the roles people hold in tenants (ACC-10), from users.role.granted.v1 and
-- users.role.revoked.v1. users owns the grants. Not tenant-owned data: it says who may act for
-- a tenant, and auth reads it across tenants for one person, so there is no row-level security.
create table role_grants (
  account_id uuid not null,
  tenant_id uuid not null,
  role text not null check (role ~ '^[a-z][a-z0-9_.]{0,62}$'),
  primary key (account_id, tenant_id, role)
);

-- The tenant a session acts for, chosen with the account switcher; null acts as a reader.
alter table sessions add column tenant_id uuid;
