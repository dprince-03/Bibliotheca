-- Baseline for email (docs/DATA_MODEL.md, the database-migrations skill). Forward-only.
-- The platform library adds its own tables after this (platform_outbox,
-- platform_processed_events), so this file no longer makes an outbox.
--
-- Emails go to people, not tenants: no row-level security on this table (CLAUDE.md rule 4).

-- The delivery history: one row per email asked for. Never the address, the words or the link
-- (ADR 0022, ADR 0023).
create table deliveries (
  id uuid primary key, -- the event ID of the job, so a repeat of the job is the same row
  account_id uuid not null,
  template text not null,
  language text not null,
  status text not null check (status in ('trying', 'sent', 'failed')),
  attempts integer not null default 0 check (attempts >= 0),
  reason_code text, -- why the last try failed
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- Erasure finds a person's rows; the clean-up finds old ones.
create index deliveries_account on deliveries (account_id);
create index deliveries_created on deliveries (created_at);
