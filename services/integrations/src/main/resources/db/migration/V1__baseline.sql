-- Baseline for integrations. Forward-only and safe with the previous version running
-- (docs/DATA_MODEL.md, the database-migrations skill).
-- Every consumed event ID is recorded so a repeat changes nothing.
create table processed_events (
  event_id uuid primary key,
  processed_at timestamptz not null default now()
);
