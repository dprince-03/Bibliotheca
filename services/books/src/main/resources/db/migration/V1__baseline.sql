-- Baseline for books (docs/DATA_MODEL.md, the database-migrations skill). Forward-only.
-- The platform library adds its own tables after this (platform_outbox,
-- platform_processed_events), so this file no longer makes an outbox.

-- Who a transaction works for. The platform library sets the tenant from the token. The scope
-- is set by this service: 'public' for book pages anyone may read, 'service' when another service
-- asks.
create function app_tenant() returns uuid language sql stable
  return nullif(current_setting('app.tenant_id', true), '')::uuid;
create function app_scope() returns text language sql stable
  return coalesce(current_setting('app.scope', true), '');

-- One book in one organisation's catalogue. Catalogues are not shared (BOK-01).
create table books (
  id uuid primary key,
  tenant_id uuid not null,
  title text not null check (char_length(title) between 1 and 300),
  subtitle text check (char_length(subtitle) between 1 and 300),
  language text check (language ~ '^[a-z]{2,3}$'), -- ISO 639
  description text check (char_length(description) between 1 and 5000),
  age_rating smallint check (age_rating in (0, 7, 12, 16, 18)), -- the youngest age it suits
  subjects text[] not null default '{}',
  accessibility jsonb not null default '{}', -- shown to readers; no rule depends on it
  status text not null default 'draft' check (status in
    ('draft', 'in_review', 'changes_needed', 'published', 'hidden', 'withdrawn')),
  published_at timestamptz, -- the first time
  version integer not null default 1,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique (tenant_id, id),
  check (status not in ('published', 'withdrawn') or published_at is not null)
);

create index books_tenant on books (tenant_id, status, id);

-- An ISBN names a format, not a book (BOK-02).
create table book_formats (
  id uuid primary key,
  tenant_id uuid not null,
  book_id uuid not null,
  position smallint not null,
  format text not null check (format in ('print', 'ebook', 'audiobook', 'video')),
  isbn text check (isbn ~ '^97[89][0-9]{10}$'),
  foreign key (tenant_id, book_id) references books (tenant_id, id) on delete cascade
);

create index book_formats_book on book_formats (book_id);
create unique index book_formats_isbn on book_formats (tenant_id, isbn) where isbn is not null;

create table book_contributors (
  tenant_id uuid not null,
  book_id uuid not null,
  position smallint not null,
  name text not null check (char_length(name) between 1 and 200),
  role text not null check (role in ('author', 'illustrator', 'narrator', 'translator', 'editor')),
  primary key (book_id, position),
  foreign key (tenant_id, book_id) references books (tenant_id, id) on delete cascade
);

-- Where a book may be offered. What an author sells joins it in slice 8.
create table book_rights (
  book_id uuid primary key,
  tenant_id uuid not null,
  public_domain boolean not null,
  territories text[] not null, -- ISO 3166-1 alpha-2; empty means everywhere
  foreign key (tenant_id, book_id) references books (tenant_id, id) on delete cascade
);

alter table books enable row level security;
alter table books force row level security; -- the service's role owns the table
create policy books_tenant on books
  using (tenant_id = app_tenant()) with check (tenant_id = app_tenant());
create policy books_service on books for select using (app_scope() = 'service');
create policy books_public on books for select
  using (app_scope() = 'public' and status = 'published');

alter table book_formats enable row level security;
alter table book_formats force row level security;
create policy book_formats_tenant on book_formats
  using (tenant_id = app_tenant()) with check (tenant_id = app_tenant());
create policy book_formats_service on book_formats for select using (app_scope() = 'service');
create policy book_formats_public on book_formats for select
  using (app_scope() = 'public'
    and exists (select 1 from books b where b.id = book_id and b.status = 'published'));

alter table book_contributors enable row level security;
alter table book_contributors force row level security;
create policy book_contributors_tenant on book_contributors
  using (tenant_id = app_tenant()) with check (tenant_id = app_tenant());
create policy book_contributors_service on book_contributors for select using (app_scope() = 'service');
create policy book_contributors_public on book_contributors for select
  using (app_scope() = 'public'
    and exists (select 1 from books b where b.id = book_id and b.status = 'published'));

alter table book_rights enable row level security;
alter table book_rights force row level security;
create policy book_rights_tenant on book_rights
  using (tenant_id = app_tenant()) with check (tenant_id = app_tenant());
create policy book_rights_service on book_rights for select using (app_scope() = 'service');
create policy book_rights_public on book_rights for select
  using (app_scope() = 'public'
    and exists (select 1 from books b where b.id = book_id and b.status = 'published'));
