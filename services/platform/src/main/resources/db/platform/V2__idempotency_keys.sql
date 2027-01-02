-- Requests done once (docs/API.md, "Idempotency"): what each key made, for 24 hours. The
-- request itself is not kept, only its hash.
create table platform_idempotency_keys (
  account_id uuid not null,
  operation text not null,
  key uuid not null,
  request_hash bytea not null,
  result_id uuid, -- set in the same transaction
  created_at timestamptz not null default now(),
  primary key (account_id, operation, key)
);

create index platform_idempotency_keys_age on platform_idempotency_keys (created_at);
