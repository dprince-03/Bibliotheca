-- The service connects as an ordinary role: superusers skip row-level security.
create role app_user login password 'app_password';
grant all on schema public to app_user;
create extension if not exists postgis;
