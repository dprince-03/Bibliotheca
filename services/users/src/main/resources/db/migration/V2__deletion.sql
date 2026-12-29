-- Account deletion (ACC-07): a 30-day wait that can be cancelled, then erasure.
alter table accounts
  add column deletion_requested_at timestamptz,
  add column erase_at timestamptz,
  -- Cancelling restores this, so a suspended account cannot escape by asking to be deleted.
  add column status_before_deletion text
    check (status_before_deletion in ('invited', 'active', 'suspended')),
  add constraint accounts_deletion check (
    (status = 'being_deleted') = (erase_at is not null and status_before_deletion is not null));

-- The sweep finds accounts whose wait is over.
create index accounts_due_for_erasure on accounts (erase_at) where status = 'being_deleted';
