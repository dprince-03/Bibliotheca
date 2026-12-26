-- A tenant-owned table with the row-level security pattern from docs/DATA_MODEL.md.
create table notes (
  id uuid primary key,
  tenant_id uuid not null,
  body text not null
);

alter table notes enable row level security;
-- The service's role owns the table; without force, owners skip the policy.
alter table notes force row level security;

create policy notes_tenant on notes
  using (tenant_id = nullif(current_setting('app.tenant_id', true), '')::uuid)
  with check (tenant_id = nullif(current_setting('app.tenant_id', true), '')::uuid);

-- What the test event handler saw.
create table handled (
  event_id uuid primary key,
  tenant_seen text not null
);
