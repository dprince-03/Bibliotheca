-- Loan rules (LIB-08) and the platform plan (LIB-03, LIB-04). One row of each per tenant, made
-- when someone first changes the rules or chooses a plan.
create table loan_rules (
  tenant_id uuid primary key references tenants (id) on delete cascade,
  loan_days integer not null check (loan_days between 1 and 365),
  max_loans integer not null check (max_loans between 1 and 100),
  max_renewals integer not null check (max_renewals between 0 and 20),
  collect_days integer not null check (collect_days between 1 and 30),
  fines_enabled boolean not null,
  fine_per_day_minor bigint check (fine_per_day_minor > 0),
  currency char(3) check (currency ~ '^[A-Z]{3}$'),
  version integer not null default 1,
  updated_at timestamptz not null default now(),
  check ((fine_per_day_minor is null) = (currency is null)),
  check (not fines_enabled or fine_per_day_minor is not null)
);

alter table loan_rules enable row level security;
alter table loan_rules force row level security;
create policy loan_rules_tenant on loan_rules
  using (tenant_id = app_tenant()) with check (tenant_id = app_tenant());

create table platform_plans (
  tenant_id uuid primary key references tenants (id) on delete cascade,
  plan text not null check (plan in ('community', 'starter', 'growth', 'network')),
  status text not null check (
    status in ('unpaid', 'active', 'grace', 'over_limit', 'restricted')),
  period_end_at timestamptz, -- null for a plan that does not end
  updated_at timestamptz not null default now()
);

alter table platform_plans enable row level security;
alter table platform_plans force row level security;
create policy platform_plans_tenant on platform_plans
  using (tenant_id = app_tenant()) with check (tenant_id = app_tenant());
