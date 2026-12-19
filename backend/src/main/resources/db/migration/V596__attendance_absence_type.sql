create table absence_type (
    id bigserial not null,
    name varchar(80) not null,
    weight numeric(3, 2) not null,
    active boolean not null default true,
    created_at timestamp not null,
    updated_at timestamp not null,
    constraint pk_absence_type primary key (id),
    constraint ck_absence_type_weight check (weight >= 0 and weight <= 1)
);

create unique index uk_absence_type_name on absence_type (lower(name));

alter table attendance add column absence_type_id bigint references absence_type (id);

create index idx_attendance_absence_type on attendance (absence_type_id) where absence_type_id is not null;

insert into absence_type (name, weight, active, created_at, updated_at)
values ('Injustificada', 1.00, true, now(), now());

insert into permission (code, module, description, fixed_to_director, sensitive) values
    ('attendance.manage_absence_types', 'attendance', 'Crear, editar y desactivar los tipos de inasistencia y su ponderación', false, false),
    ('attendance.assign_absence_type', 'attendance', 'Ver los tipos de inasistencia y asignar uno a una inasistencia registrada', false, false);

insert into role_permission (role, permission_id)
select grants.role, permission.id
from (values
    ('DIRECTOR', 'attendance.manage_absence_types'),
    ('DIRECTOR', 'attendance.assign_absence_type'),
    ('SUBDIRECTOR', 'attendance.assign_absence_type'),
    ('PRECEPTOR', 'attendance.assign_absence_type')
) as grants (role, code)
join permission on permission.code = grants.code;
