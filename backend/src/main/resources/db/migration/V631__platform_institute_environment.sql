alter table platform_institute add column environment varchar(10) not null default 'PROD';
alter table platform_institute add constraint ck_platform_institute_environment check (environment in ('PROD', 'DEV'));
alter table platform_institute add column host_label varchar(60);
alter table platform_institute drop constraint uk_platform_institute_name;
create unique index uk_platform_institute_name_environment on platform_institute (lower(name), environment);
