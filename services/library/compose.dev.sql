-- Dev only. The postgis image adds the extension, which needs a superuser; the service is not one.
create role library login password 'dev_only_password';
grant all on schema public to library;
