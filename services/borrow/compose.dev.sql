-- Dev only. The service is an ordinary user, so row-level security applies to it.
create role borrow login password 'dev_only_password';
grant all on schema public to borrow;
