-- Tables the platform library owns (ADR 0020), with their own history table
-- (platform_schema_history). They hold no tenant data and have no row-level
-- security.

-- Events written in the same transaction as the change; the relay sends
-- them in seq order and sets sent_at (docs/EVENTS_AND_JOBS.md, rule 3).
create table platform_outbox (
  seq bigint generated always as identity primary key,
  event_id uuid not null unique,
  topic text not null,
  message_key text not null,
  payload bytea not null,
  created_at timestamptz not null default now(),
  sent_at timestamptz
);

create index platform_outbox_unsent on platform_outbox (seq) where sent_at is null;

-- Events each consumer has handled, so a repeat is skipped (rule 4).
create table platform_processed_events (
  consumer text not null,
  event_id uuid not null,
  processed_at timestamptz not null default now(),
  primary key (consumer, event_id)
);

create index platform_processed_events_age on platform_processed_events (processed_at);
