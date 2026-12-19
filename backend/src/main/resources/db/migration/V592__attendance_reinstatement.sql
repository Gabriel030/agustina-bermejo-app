create table attendance_reinstatement_setting (
    id smallint not null,
    max_per_student_and_cycle integer,
    updated_at timestamp not null,
    updated_by_id bigint references person (id),
    constraint pk_attendance_reinstatement_setting primary key (id),
    constraint ck_attendance_reinstatement_setting_singleton check (id = 1),
    constraint ck_attendance_reinstatement_setting_max check (max_per_student_and_cycle is null or max_per_student_and_cycle >= 1)
);

create index idx_attendance_reinstatement_setting_updated_by on attendance_reinstatement_setting (updated_by_id) where updated_by_id is not null;

create table attendance_reinstatement (
    id bigserial not null,
    program_enrollment_id bigint not null references subject_section_enrollment (id) on delete cascade,
    student_id bigint not null references student (id),
    cycle_id bigint references academic_offering_cycle (id),
    reason varchar(500) not null,
    reinstated_by_id bigint not null references person (id),
    created_at timestamp not null,
    constraint pk_attendance_reinstatement primary key (id),
    constraint uk_attendance_reinstatement_enrollment unique (program_enrollment_id)
);

create index idx_attendance_reinstatement_student_cycle on attendance_reinstatement (student_id, cycle_id);
create index idx_attendance_reinstatement_cycle on attendance_reinstatement (cycle_id) where cycle_id is not null;
create index idx_attendance_reinstatement_reinstated_by on attendance_reinstatement (reinstated_by_id);

insert into permission (code, module, description, fixed_to_director, sensitive) values
    ('attendance.reinstate', 'attendance', 'Reincorporar a un alumno que quedó libre por inasistencias en una comisión, con motivo', false, false),
    ('attendance.configure_reinstatement', 'attendance', 'Fijar el tope de reincorporaciones por alumno y ciclo; sin tope la reincorporación queda deshabilitada', false, false);

insert into role_permission (role, permission_id)
select grants.role, permission.id
from (values
    ('DIRECTOR', 'attendance.reinstate'),
    ('SUBDIRECTOR', 'attendance.reinstate'),
    ('DIRECTOR', 'attendance.configure_reinstatement')
) as grants (role, code)
join permission on permission.code = grants.code;
