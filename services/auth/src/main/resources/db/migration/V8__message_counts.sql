-- How many emails of one type an account was sent lately, so nobody can flood a person's mailbox
-- by asking for links again and again. Not tenant-owned. Rows go with the account's credentials.
create table message_counts (
  account_id uuid not null references credentials (account_id) on delete cascade,
  type text not null check (type in ('verify_email', 'already_registered', 'reset_password')),
  window_started_at timestamptz not null,
  sent int not null check (sent > 0),
  primary key (account_id, type)
);

-- For the hourly clean-up of rows that no longer matter.
create index sign_in_failures_by_time on sign_in_failures (first_failed_at);
