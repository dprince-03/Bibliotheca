-- Baseline for library. Forward-only and safe with the previous version running
-- (docs/DATA_MODEL.md, the database-migrations skill).
create extension if not exists postgis;

-- Events are written here in the same transaction as the change; a relay
-- publishes them to Kafka and keeps the trace (docs/EVENTS_AND_JOBS.md).
create table outbox (
  id uuid primary key,
  topic text not null,
  key text not null,
  payload bytea not null,
  traceparent text,
  created_at timestamptz not null default now(),
  published_at timestamptz
);

create index outbox_unpublished on outbox (created_at) where published_at is null;

-- Every consumed event ID is recorded so a repeat changes nothing.
create table processed_events (
  event_id uuid primary key,
  processed_at timestamptz not null default now()
);
