-- Baseline for auth (docs/DATA_MODEL.md, the database-migrations skill). Forward-only.
-- The platform library adds its own tables after this (platform_*).

-- Keys that sign access tokens (ADR 0021). Not tenant-owned: one key set for the platform, so
-- there is no row-level security. The private key is sealed with the master key, which is never
-- stored here; the public key is kept in the clear for the key set.
create table signing_keys (
  kid uuid primary key,
  algorithm text not null check (algorithm = 'RS256'),
  public_jwk jsonb not null,
  private_jwk_sealed bytea not null,
  publish_from timestamptz not null,
  sign_from timestamptz not null,
  sign_until timestamptz not null,
  publish_until timestamptz not null,
  created_at timestamptz not null default now(),
  constraint signing_keys_order check (
    publish_from <= sign_from and sign_from < sign_until and sign_until <= publish_until)
);
