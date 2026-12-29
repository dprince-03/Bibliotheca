-- Password reset links (ACC-02): 30 minutes, work once, only the SHA-256 of the token is kept.
-- Not tenant-owned. Rows go with the account's credentials.
create table password_resets (
  token_hash bytea primary key check (length(token_hash) = 32),
  account_id uuid not null references credentials (account_id) on delete cascade,
  expires_at timestamptz not null,
  used_at timestamptz
);

create index password_resets_by_account on password_resets (account_id);

-- A reset ends every session.
alter table sessions drop constraint sessions_end_reason_check;
alter table sessions add constraint sessions_end_reason_check
  check (end_reason in ('signed_out', 'refresh_reused', 'suspended', 'deleted', 'password_reset'));
