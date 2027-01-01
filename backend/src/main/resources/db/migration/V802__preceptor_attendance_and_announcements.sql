alter table attendance alter column recorded_by_id drop not null;
alter table attendance add column recorded_by_person_id bigint;
alter table attendance add constraint fk_attendance_recorded_by_person foreign key (recorded_by_person_id) references person;
alter table attendance add constraint attendance_recorder_check check (num_nonnulls(recorded_by_id, recorded_by_person_id) >= 1);
create index ix_attendance_recorded_by_person on attendance (recorded_by_person_id);

alter table class_session alter column created_by_id drop not null;
alter table class_session add column created_by_person_id bigint;
alter table class_session add constraint fk_class_session_created_by_person foreign key (created_by_person_id) references person;
alter table class_session add constraint class_session_creator_check check (num_nonnulls(created_by_id, created_by_person_id) >= 1);
create index ix_class_session_created_by_person on class_session (created_by_person_id);

alter table attendance_correction alter column corrected_by_id drop not null;
alter table attendance_correction add column corrected_by_person_id bigint;
alter table attendance_correction add constraint fk_attendance_correction_corrected_by_person foreign key (corrected_by_person_id) references person;
alter table attendance_correction add constraint attendance_correction_author_check check (num_nonnulls(corrected_by_id, corrected_by_person_id) >= 1);
create index ix_attendance_correction_corrected_by_person on attendance_correction (corrected_by_person_id);

insert into permission (code, module, description, fixed_to_director, sensitive) values
    ('attendance.cover_absent_teacher', 'attendance', 'Tomar asistencia de las comisiones asignadas cuando el docente está ausente', false, false),
    ('announcement.publish_all_sections', 'announcement', 'Publicar y editar avisos de todas las comisiones, sin limitarse a las que dicta o tiene asignadas', false, false);

insert into role_permission (role, permission_id)
select role_permission.role, publish.id
from role_permission
join permission held on held.id = role_permission.permission_id and held.code = 'announcement.access_all_sections'
join permission publish on publish.code = 'announcement.publish_all_sections'
where role_permission.role <> 'PRECEPTOR';

insert into role_permission (role, permission_id)
select grants.role, permission.id
from (values
    ('PRECEPTOR', 'attendance.cover_absent_teacher'),
    ('DIRECTOR', 'attendance.cover_absent_teacher'),
    ('PRECEPTOR', 'announcement.create'),
    ('PRECEPTOR', 'announcement.read'),
    ('PRECEPTOR', 'announcement.update'),
    ('PRECEPTOR', 'announcement.delete'),
    ('PRECEPTOR', 'announcement.preview_audience')
) as grants (role, code)
join permission on permission.code = grants.code;

insert into role_base_permission (role_id, permission_id)
select role.id, permission.id
from role_permission
join role on role.id = role_permission.role_id
join permission on permission.id = role_permission.permission_id
where (permission.code = 'announcement.publish_all_sections'
    or (role_permission.role = 'DIRECTOR' and permission.code = 'attendance.cover_absent_teacher')
    or (role_permission.role = 'PRECEPTOR' and permission.code in (
        'attendance.cover_absent_teacher', 'announcement.create', 'announcement.read', 'announcement.update',
        'announcement.delete', 'announcement.preview_audience')))
  and not exists (select 1 from role_base_permission existing
                  where existing.role_id = role.id and existing.permission_id = permission.id);
