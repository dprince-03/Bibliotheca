-- Dev only. An ordinary user, as in production.
create role users login password 'dev_only_password';
grant all on schema public to users;
