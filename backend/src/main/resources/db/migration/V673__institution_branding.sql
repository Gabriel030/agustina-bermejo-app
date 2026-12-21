create table institution_branding (
    kind varchar(10) primary key,
    content_type varchar(40) not null,
    content bytea not null,
    updated_at timestamp(6) not null,
    updated_by_id bigint references person,
    constraint institution_branding_kind_enum check (kind in ('LIGHT', 'DARK', 'ICON')),
    constraint institution_branding_size check (octet_length(content) <= 1048576)
);

create index ix_institution_branding_updated_by on institution_branding (updated_by_id);

insert into permission (code, module, description, fixed_to_director, sensitive) values
    ('identity.manage_branding', 'identity', 'Cargar y quitar los logos y el ícono de la institución', false, false);

insert into role_permission (role, permission_id)
select 'DIRECTOR', permission.id
from permission
where permission.code = 'identity.manage_branding';
