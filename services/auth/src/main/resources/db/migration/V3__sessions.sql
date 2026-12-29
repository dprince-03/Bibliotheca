-- Sessions, refresh tokens and sign-in throttling (ACC-06, docs/SECURITY_AND_PRIVACY.md).
-- Not tenant-owned: sessions belong to people, so there is no row-level security.

-- Set from users.account.suspended.v1: a suspended account cannot sign in.
alter table credentials add column suspended_at timestamptz;

create table sessions (
  id uuid primary key,
  account_id uuid not null,
  created_at timestamptz not null,
  last_used_at timestamptz not null,
  ended_at timestamptz,
  end_reason text check (end_reason in ('signed_out', 'refresh_reused', 'suspended', 'deleted')),
  constraint sessions_ended check ((ended_at is null) = (end_reason is null))
);

create index sessions_by_account on sessions (account_id) where ended_at is null;

-- Each refresh is a new token; the old one is kept, marked used, so a second use is caught.
create table refresh_tokens (
  token_hash bytea primary key check (length(token_hash) = 32),
  session_id uuid not null references sessions (id) on delete cascade,
  issued_at timestamptz not null,
  used_at timestamptz
);

create index refresh_tokens_by_session on refresh_tokens (session_id);

-- Failed sign-ins per address, whether or not it has an account. Keyed by the SHA-256 of the
-- address in lower case, so the table holds no addresses.
create table sign_in_failures (
  address_hash bytea primary key check (length(address_hash) = 32),
  failures int not null default 0 check (failures >= 0),
  first_failed_at timestamptz,
  locked_until timestamptz
);
