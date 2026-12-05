insert into permission (code, module, description, fixed_to_director, sensitive) values
    ('analytics.read_attendance_risk', 'analytics', 'Ver el listado y el conteo de alumnos en riesgo de asistencia', false, false);

insert into role_permission (role, permission_id)
select grants.role, permission.id
from (values
    ('DIRECTOR', 'analytics.read_attendance_risk'),
    ('ADMINISTRATIVO', 'analytics.read_attendance_risk'),
    ('PRECEPTOR', 'analytics.read_attendance_risk')
) as grants (role, code)
join permission on permission.code = grants.code;
