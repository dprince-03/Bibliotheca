-- Email and password sign-in (ACC-01), and email verification links.
-- Not tenant-owned: an account is a person, and works in every tenant (ACC-02), so there is no
-- row-level security. Personal data: see PERSONAL_DATA.md.

create table credentials (
  account_id uuid primary key,
  email text not null check (email <> '' and length(email) <= 254),
  password_hash text not null check (password_hash like '$argon2id$%'),
  email_verified_at timestamptz,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- One account per address, whatever its case.
create unique index credentials_email on credentials (lower(email));

-- Only the SHA-256 of the link's token is stored. A link works once (used_at) and expires.
create table email_verifications (
  token_hash bytea primary key check (length(token_hash) = 32),
  account_id uuid not null references credentials (account_id) on delete cascade,
  expires_at timestamptz not null,
  used_at timestamptz,
  created_at timestamptz not null default now()
);

create index email_verifications_account on email_verifications (account_id);
