alter table program
    add column attendance_regime varchar(20) not null default 'PER_CLASS',
    add column class_hour_minutes integer;

alter table program
    add constraint ck_program_attendance_regime check (attendance_regime in ('PER_CLASS', 'PER_HOUR')),
    add constraint ck_program_class_hour_minutes check (class_hour_minutes is null or class_hour_minutes between 1 and 240),
    add constraint ck_program_per_hour_needs_minutes check (attendance_regime = 'PER_CLASS' or class_hour_minutes is not null);

insert into permission (code, module, description, fixed_to_director, sensitive) values
    ('attendance.configure_regime', 'attendance', 'Elegir el régimen de asistencia de una carrera (por clase o por hora cátedra) y la duración de la hora cátedra', false, false);

insert into role_permission (role, permission_id)
select 'DIRECTOR', id from permission where code = 'attendance.configure_regime';
