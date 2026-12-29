-- Baseline for users (docs/DATA_MODEL.md, the database-migrations skill). Forward-only.
-- The platform library adds its own tables after this (platform_outbox,
-- platform_processed_events), so this file no longer makes an outbox.
--
-- Accounts are people, not tenants: no row-level security on these tables (CLAUDE.md rule 4).

-- One row per account, made from auth.account.registered.v1 (or on first use, if the event is
-- slow). A deleted account keeps this row, IDs and dates only, so it is never made again.
create table accounts (
  id uuid primary key,
  status text not null default 'active'
    check (status in ('invited', 'active', 'suspended', 'being_deleted', 'deleted')),
  created_at timestamptz not null default now(),
  status_changed_at timestamptz not null default now()
);

-- What the person tells us about themselves. Every column is optional.
create table profiles (
  account_id uuid primary key references accounts (id) on delete cascade,
  display_name text check (char_length(display_name) between 1 and 80),
  language text check (language ~ '^[a-z]{2,3}(-[A-Za-z0-9]{2,8})*$'), -- BCP 47
  country text check (country ~ '^[A-Z]{2}$'), -- ISO 3166-1 alpha-2
  updated_at timestamptz not null default now()
);

-- Settings that follow the person to every device (RD-03, RD-10).
create table preferences (
  account_id uuid primary key references accounts (id) on delete cascade,
  low_data_mode boolean not null default false,
  theme text not null default 'system' check (theme in ('system', 'light', 'dark', 'sepia')),
  text_size text not null default 'medium'
    check (text_size in ('small', 'medium', 'large', 'extra_large')),
  dyslexia_font boolean not null default false,
  reduce_motion boolean not null default false,
  updated_at timestamptz not null default now()
);
