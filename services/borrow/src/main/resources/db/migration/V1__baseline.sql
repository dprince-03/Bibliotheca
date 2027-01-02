-- Baseline for borrow (docs/DATA_MODEL.md, the database-migrations skill). Forward-only.
-- The platform library adds its own tables after this (platform_outbox and the like), so this
-- file no longer makes an outbox.

-- Who a transaction works for. The platform library sets the tenant from the token.
create function app_tenant() returns uuid language sql stable
  return nullif(current_setting('app.tenant_id', true), '')::uuid;

-- One printed book on a shelf (BOK-05). books owns the book and library the branch; this keeps
-- their IDs. 'reserved', 'on_loan' and 'overdue' come from lending, never from a person's edit.
create table copies (
  id uuid primary key,
  tenant_id uuid not null,
  book_id uuid not null,
  branch_id uuid not null,
  barcode text not null check (char_length(barcode) between 1 and 64),
  status text not null default 'available' check (status in
    ('available', 'reserved', 'on_loan', 'overdue', 'lost', 'damaged')),
  removed_at timestamptz, -- the row stays, because loans point at it
  version integer not null default 1,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique (tenant_id, id),
  check (removed_at is null or status in ('available', 'lost', 'damaged'))
);

create unique index copies_barcode on copies (tenant_id, barcode) where removed_at is null;
create index copies_tenant on copies (tenant_id, id) where removed_at is null;
create index copies_shelf on copies (tenant_id, book_id, branch_id) where removed_at is null;
create index copies_branch on copies (tenant_id, branch_id, id) where removed_at is null;

alter table copies enable row level security;
alter table copies force row level security; -- the service's role owns the table
create policy copies_tenant on copies
  using (tenant_id = app_tenant()) with check (tenant_id = app_tenant());
