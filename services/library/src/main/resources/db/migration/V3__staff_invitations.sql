-- Staff invitations (ACC-09). The address itself is never stored (ADR 0023): a hash, to notice
-- the same one again, and a hint such as a•••@example.org, so the owner can tell them apart.
-- Rows go 30 days after they end.
create table staff_invitations (
  id uuid primary key,
  tenant_id uuid not null references tenants (id) on delete cascade,
  role text not null check (role in ('manager', 'librarian', 'school_librarian', 'teacher')),
  email_hash bytea not null check (octet_length(email_hash) = 32),
  email_hint text not null,
  token_hash bytea not null unique check (octet_length(token_hash) = 32), -- the link's secret
  invited_by uuid not null,
  created_at timestamptz not null,
  expires_at timestamptz not null,
  accepted_at timestamptz,
  accepted_by uuid,
  revoked_at timestamptz, -- taken back, or replaced by a newer one
  check ((accepted_at is null) = (accepted_by is null)),
  check (accepted_at is null or revoked_at is null)
);

-- One open invitation for an address in a tenant.
create unique index staff_invitations_open on staff_invitations (tenant_id, email_hash)
  where accepted_at is null and revoked_at is null;
create index staff_invitations_tenant on staff_invitations (tenant_id, created_at);
create index staff_invitations_expiry on staff_invitations (expires_at);

alter table staff_invitations enable row level security;
alter table staff_invitations force row level security;
create policy staff_invitations_tenant on staff_invitations
  using (tenant_id = app_tenant()) with check (tenant_id = app_tenant());
-- Whoever has the link, and only the invitation it is for.
create policy staff_invitations_holder on staff_invitations for select
  using (token_hash = decode(nullif(current_setting('app.invitation', true), ''), 'hex'));
-- The clean-up of every tenant's old ones.
create policy staff_invitations_sweep_read on staff_invitations for select
  using (app_scope() = 'sweep');
create policy staff_invitations_sweep on staff_invitations for delete
  using (app_scope() = 'sweep');
