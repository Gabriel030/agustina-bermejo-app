create table report_signatory_setting (
    report_type varchar(60) not null,
    signatory1_id bigint references certificate_signatory (id),
    signatory2_id bigint references certificate_signatory (id),
    updated_at timestamp not null,
    constraint pk_report_signatory_setting primary key (report_type),
    constraint ck_report_signatory_setting_distinct check (
        signatory1_id is null or signatory2_id is null or signatory1_id <> signatory2_id)
);

create index idx_report_signatory_setting_signatory1 on report_signatory_setting (signatory1_id) where signatory1_id is not null;
create index idx_report_signatory_setting_signatory2 on report_signatory_setting (signatory2_id) where signatory2_id is not null;

insert into permission (code, module, description, fixed_to_director, sensitive) values
    ('reports.read', 'reports', 'Ver el catálogo de reportes y quién firma cada uno', false, false),
    ('reports.configure_signatories', 'reports', 'Elegir quién firma cada tipo de reporte exportado', false, false);

insert into role_permission (role, permission_id)
select grants.role, permission.id
from (values
    ('ADMINISTRATIVO', 'reports.read'),
    ('DIRECTOR', 'reports.read'),
    ('DIRECTOR', 'reports.configure_signatories')
) as grants (role, code)
join permission on permission.code = grants.code;
