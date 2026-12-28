-- Baseline for audit (docs/DATA_MODEL.md, the database-migrations skill). Forward-only.
-- The platform library adds its own tables after this (platform_*).

-- One row per sensitive action (docs/SECURITY_AND_PRIVACY.md, "Audit"). IDs and codes only.
-- Not tenant-owned: records belong to the platform and are read by staff across tenants, so
-- there is no row-level security; reading needs the audit.read role instead.
create table audit_records (
  id uuid primary key, -- the event ID, so a repeated event adds nothing
  occurred_at timestamptz not null,
  recorded_at timestamptz not null default now(),
  producer text not null check (producer <> ''),
  action text not null check (action ~ '^[a-z]+(\.[a-z][a-z-]*){2,}$'),
  actor_type text not null check (actor_type in ('account', 'service')),
  actor_account_id uuid,
  tenant_id uuid,
  target_type text check (target_type ~ '^[a-z][a-z_]*$'),
  target_id text check (target_id <> ''),
  reason_code text check (reason_code ~ '^[A-Z][A-Z0-9]*(_[A-Z0-9]+)*$'),
  trace_id text check (trace_id ~ '^[0-9a-f]{32}$'),
  constraint audit_records_actor check ((actor_type = 'account') = (actor_account_id is not null)),
  constraint audit_records_target check ((target_type is null) = (target_id is null))
);

-- Newest first, for the list and its cursor; one index per filter the staff admin uses.
create index audit_records_newest on audit_records (occurred_at desc, id desc);
create index audit_records_by_tenant on audit_records (tenant_id, occurred_at desc, id desc)
  where tenant_id is not null;
create index audit_records_by_actor on audit_records (actor_account_id, occurred_at desc, id desc)
  where actor_account_id is not null;
create index audit_records_by_target on audit_records (target_type, target_id, occurred_at desc, id desc)
  where target_type is not null;

-- Append-only, enforced by the database and not only the code: no update, no truncate, and
-- delete only once a record is past the 7 years it must be kept.
create function audit_records_append_only() returns trigger
language plpgsql as $$
begin
  if tg_op = 'DELETE' then
    if old.occurred_at < now() - interval '7 years' then
      return old;
    end if;
  end if;
  raise exception 'audit records are append-only' using errcode = 'insufficient_privilege';
end;
$$;

create trigger audit_records_no_change
  before update or delete on audit_records
  for each row execute function audit_records_append_only();

create trigger audit_records_no_truncate
  before truncate on audit_records
  for each statement execute function audit_records_append_only();
