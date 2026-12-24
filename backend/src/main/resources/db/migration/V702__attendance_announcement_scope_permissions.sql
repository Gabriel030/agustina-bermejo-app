insert into permission (code, module, description, fixed_to_director, sensitive) values
    ('attendance.access_all_sections', 'attendance', 'Ver y exportar la asistencia y el libro de clase de todas las comisiones, sin limitarse a las que dicta o tiene asignadas', false, false),
    ('announcement.access_all_sections', 'announcement', 'Ver los avisos y sus lecturas de todas las comisiones, sin limitarse a las que dicta o tiene asignadas', false, false);

insert into role_permission (role, permission_id)
select grants.role, permission.id
from (values
    ('PRECEPTOR', 'attendance.access_all_sections'),
    ('ADMINISTRATIVO', 'attendance.access_all_sections'),
    ('SUBDIRECTOR', 'attendance.access_all_sections'),
    ('DIRECTOR', 'attendance.access_all_sections'),
    ('PRECEPTOR', 'announcement.access_all_sections'),
    ('DIRECTOR', 'announcement.access_all_sections')
) as grants (role, code)
join permission on permission.code = grants.code;

insert into role_base_permission (role_id, permission_id)
select role.id, permission.id
from role_permission
join role on role.id = role_permission.role_id
join permission on permission.id = role_permission.permission_id
where permission.code in ('attendance.access_all_sections', 'announcement.access_all_sections');
