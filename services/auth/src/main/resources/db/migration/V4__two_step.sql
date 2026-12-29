-- Two-step sign-in with an authenticator app and backup codes (ACC-03, ACC-04).
-- Not tenant-owned. Rows go with the account's credentials (foreign key cascade).

-- One authenticator app per account. The secret is sealed with the master key (ADR 0021).
create table mfa_factors (
  account_id uuid primary key references credentials (account_id) on delete cascade,
  secret_sealed bytea not null,
  confirmed_at timestamptz, -- null until a first code from the app confirms it
  last_used_step bigint not null default -1, -- no 30-second step works twice
  created_at timestamptz not null default now()
);

-- Only hashes, salted with the account ID. Each code works once.
create table backup_codes (
  code_hash bytea primary key check (length(code_hash) = 32),
  account_id uuid not null references credentials (account_id) on delete cascade,
  used_at timestamptz
);

create index backup_codes_by_account on backup_codes (account_id);

-- Between a right password and a right code: 5 minutes, at most 5 wrong codes.
create table mfa_challenges (
  token_hash bytea primary key check (length(token_hash) = 32),
  account_id uuid not null references credentials (account_id) on delete cascade,
  expires_at timestamptz not null,
  attempts int not null default 0,
  used_at timestamptz
);

-- Whether a session passed two-step sign-in: its refreshed tokens say so too.
alter table sessions add column two_step boolean not null default false;
