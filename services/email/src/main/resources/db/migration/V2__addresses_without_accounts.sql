-- An invitation goes to an address that may have no account. Such a row holds nothing about a
-- person, and goes after 90 days like the others.
alter table deliveries alter column account_id drop not null;
