-- Registration documents are kept by files. This service claims each one when the application is
-- sent; files checks then that the applicant uploaded it. Until claimed_at is set a document is
-- only an ID somebody typed, so nobody is let in because of it.
alter table application_documents add column claimed_at timestamptz;
create index application_documents_file on application_documents (file_id);

-- Files to delete in files, because no application uses them any more. A row is also written just
-- before claiming, so a crash between the two leaves nothing behind.
create table document_releases (
  file_id uuid not null,
  account_id uuid not null, -- who uploaded it: only their files are ever deleted
  due_at timestamptz not null,
  tries integer not null default 0,
  primary key (file_id, account_id)
);

create index document_releases_due on document_releases (due_at);

alter table document_releases enable row level security;
alter table document_releases force row level security;
create policy document_releases_account on document_releases
  using (account_id = app_account()) with check (account_id = app_account());
create policy document_releases_sweep on document_releases
  using (app_scope() = 'sweep') with check (app_scope() = 'sweep');
