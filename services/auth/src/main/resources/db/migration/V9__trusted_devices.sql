-- Devices that skip the code at sign-in for a while, because a code was entered there
-- ("remember this device"). Only the SHA-256 of the device's token is kept. The password is still
-- needed. Not tenant-owned. Rows go with the account's credentials.
create table trusted_devices (
  token_hash bytea primary key check (length(token_hash) = 32),
  account_id uuid not null references credentials (account_id) on delete cascade,
  expires_at timestamptz not null
);

create index trusted_devices_by_account on trusted_devices (account_id);
