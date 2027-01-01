-- Baseline for library (docs/DATA_MODEL.md, the database-migrations skill). Forward-only.
-- The platform library adds its own tables after this (platform_outbox,
-- platform_processed_events), so this file no longer makes an outbox.
--
-- Only a superuser can add PostGIS, and the service is not one (superusers skip row-level
-- security), so it is added when the database is made. Then this line does nothing.
create extension if not exists postgis;

-- Who a transaction works for. The platform library sets the tenant and the account from the
-- token. The scope is set by this service, only for the few jobs that cross tenants: 'review'
-- (platform staff, after their role is checked) and 'public' (library pages).
create function app_tenant() returns uuid language sql stable
  return nullif(current_setting('app.tenant_id', true), '')::uuid;
create function app_account() returns uuid language sql stable
  return nullif(current_setting('app.account_id', true), '')::uuid;
create function app_scope() returns text language sql stable
  return coalesce(current_setting('app.scope', true), '');

-- A library or a school. Its own ID is the tenant ID every other table carries.
create table tenants (
  id uuid primary key,
  type text not null check (type in ('library', 'school')),
  name text not null check (char_length(name) between 1 and 120),
  country text not null check (country ~ '^[A-Z]{2}$'), -- ISO 3166-1 alpha-2
  status text not null default 'draft' check (
    status in ('draft', 'submitted', 'in_review', 'needs_information', 'approved', 'rejected')),
  created_by uuid not null, -- the person who registered it
  version integer not null default 1,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create index tenants_created_by on tenants (created_by);

alter table tenants enable row level security;
alter table tenants force row level security; -- the service's role owns the table
create policy tenants_tenant on tenants
  using (id = app_tenant()) with check (id = app_tenant());
create policy tenants_applicant on tenants
  using (created_by = app_account()) with check (created_by = app_account());
create policy tenants_review on tenants
  using (app_scope() = 'review') with check (app_scope() = 'review');
create policy tenants_public on tenants for select
  using (app_scope() = 'public' and status = 'approved' and type = 'library');

-- The registration of one tenant. Where it stands is tenants.status.
create table applications (
  id uuid primary key,
  tenant_id uuid not null unique references tenants (id) on delete cascade,
  submitted_at timestamptz, -- the latest time, so the queue is fair after a question
  reviewer_id uuid,
  created_at timestamptz not null default now()
);

create index applications_queue on applications (submitted_at, id) where submitted_at is not null;

-- Government registration documents. files owns the files; this keeps their IDs.
create table application_documents (
  application_id uuid not null references applications (id) on delete cascade,
  tenant_id uuid not null references tenants (id) on delete cascade,
  file_id uuid not null,
  position integer not null,
  primary key (application_id, file_id)
);

-- Every decision, because staff can ask for more several times before the last one.
create table application_decisions (
  id uuid primary key,
  application_id uuid not null references applications (id) on delete cascade,
  tenant_id uuid not null references tenants (id) on delete cascade,
  decision text not null check (decision in ('approved', 'rejected', 'needs_information')),
  reason_code text check (reason_code ~ '^[A-Z][A-Z_]*$'),
  reason text check (char_length(reason) between 1 and 1000), -- never leaves this service
  decided_by uuid not null,
  decided_at timestamptz not null,
  check (decision = 'approved' or (reason_code is not null and reason is not null))
);

create index application_decisions_latest on application_decisions (application_id, decided_at desc);

create table branches (
  id uuid primary key,
  tenant_id uuid not null references tenants (id) on delete cascade,
  name text not null check (char_length(name) between 1 and 120),
  -- Both may be empty only in an unfinished application.
  address text check (char_length(address) between 1 and 300),
  latitude double precision check (latitude between -90 and 90),
  longitude double precision check (longitude between -180 and 180),
  location geography (point, 4326) generated always as (
    st_setsrid(st_makepoint(longitude, latitude), 4326)::geography) stored,
  opening_hours jsonb not null default '{}', -- no rule depends on it
  version integer not null default 1,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  closed_at timestamptz, -- kept, because loans and copies refer to it
  check ((latitude is null) = (longitude is null))
);

create index branches_tenant on branches (tenant_id, id);
-- For libraries near a place. Not an index on location: under row-level security PostgreSQL
-- cannot use one, because PostGIS's operators are not leakproof. Comparing numbers is.
create index branches_place on branches (latitude, longitude) where closed_at is null;

alter table applications enable row level security;
alter table applications force row level security;
create policy applications_tenant on applications
  using (tenant_id = app_tenant()) with check (tenant_id = app_tenant());
create policy applications_applicant on applications
  using (exists (select 1 from tenants t where t.id = tenant_id and t.created_by = app_account()))
  with check (exists (select 1 from tenants t where t.id = tenant_id and t.created_by = app_account()));
create policy applications_review on applications
  using (app_scope() = 'review') with check (app_scope() = 'review');

alter table application_documents enable row level security;
alter table application_documents force row level security;
create policy application_documents_tenant on application_documents
  using (tenant_id = app_tenant()) with check (tenant_id = app_tenant());
create policy application_documents_applicant on application_documents
  using (exists (select 1 from tenants t where t.id = tenant_id and t.created_by = app_account()))
  with check (exists (select 1 from tenants t where t.id = tenant_id and t.created_by = app_account()));
create policy application_documents_review on application_documents for select
  using (app_scope() = 'review');

alter table application_decisions enable row level security;
alter table application_decisions force row level security;
create policy application_decisions_tenant on application_decisions for select
  using (tenant_id = app_tenant());
create policy application_decisions_applicant on application_decisions for select
  using (exists (select 1 from tenants t where t.id = tenant_id and t.created_by = app_account()));
create policy application_decisions_review on application_decisions
  using (app_scope() = 'review') with check (app_scope() = 'review');

alter table branches enable row level security;
alter table branches force row level security;
create policy branches_tenant on branches
  using (tenant_id = app_tenant()) with check (tenant_id = app_tenant());
-- Whoever registered it, until it is approved. After that, its staff.
create policy branches_applicant on branches
  using (exists (select 1 from tenants t
    where t.id = tenant_id and t.created_by = app_account() and t.status <> 'approved'))
  with check (exists (select 1 from tenants t
    where t.id = tenant_id and t.created_by = app_account() and t.status <> 'approved'));
create policy branches_review on branches for select using (app_scope() = 'review');
create policy branches_public on branches for select
  using (app_scope() = 'public' and closed_at is null
    and exists (select 1 from tenants t
      where t.id = tenant_id and t.status = 'approved' and t.type = 'library'));
