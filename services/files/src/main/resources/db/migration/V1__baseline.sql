-- Baseline for files (docs/DATA_MODEL.md, the database-migrations skill). Forward-only.
-- The platform library adds its own tables after this (platform_outbox,
-- platform_processed_events), so this file no longer makes an outbox.

-- Who a transaction works for. The platform library sets the account from the token. The scope
-- 'files' is set by this service for the scan, the clean-up and the owning services' calls.
create function app_account() returns uuid language sql stable
  return nullif(current_setting('app.account_id', true), '')::uuid;
create function app_scope() returns text language sql stable
  return coalesce(current_setting('app.scope', true), '');

-- A file's record. The file itself is in object storage. Its name is never asked for: names
-- often hold people's names.
create table files (
  id uuid primary key,
  account_id uuid not null, -- who uploaded it
  tenant_id uuid, -- the organisation they worked for then, if any
  purpose text not null, -- decides the owning service
  content_type text not null,
  size_bytes bigint not null check (size_bytes > 0),
  status text not null default 'waiting' check (
    status in ('waiting', 'checking', 'ready', 'blocked', 'removed')),
  reason_code text check (reason_code ~ '^[A-Z][A-Z_]*$'),
  sha256 text check (sha256 ~ '^[0-9a-f]{64}$'),
  scan_key text, -- the copy in quarantine that is scanned
  scan_tries integer not null default 0,
  next_scan_at timestamptz, -- when to ask again if no answer came
  incoming_cleared boolean not null default false, -- what the upload link wrote is gone; for a removed file, everything is
  cleared_at timestamptz, -- when the sweep last looked at it
  created_at timestamptz not null,
  upload_expires_at timestamptz not null,
  uploaded_at timestamptz,
  decided_at timestamptz, -- when it was scanned or removed
  claimed_at timestamptz, -- when the owning service began to use it
  check (status <> 'checking' or (scan_key is not null and next_scan_at is not null))
);

create index files_account on files (account_id, created_at);
create index files_scans on files (next_scan_at) where status = 'checking';
create index files_unclaimed on files (decided_at) where status in ('ready', 'blocked') and claimed_at is null;
create index files_to_clear on files (upload_expires_at) where not incoming_cleared;
create index files_removed on files (created_at) where status = 'removed';
create index files_scanned on files (id) where status in ('ready', 'blocked') and scan_key is not null;

alter table files enable row level security;
alter table files force row level security; -- the service's role owns the table
create policy files_uploader on files
  using (account_id = app_account()) with check (account_id = app_account());
create policy files_service on files
  using (app_scope() = 'files') with check (app_scope() = 'files');
