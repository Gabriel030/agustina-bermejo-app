insert into permission (code, module, description, fixed_to_director, sensitive) values
    ('attendance.read_regime', 'attendance', 'Ver el régimen de asistencia de una carrera (por clase o por hora cátedra) sin poder editarlo', false, false);

insert into role_permission (role, permission_id)
select grants.role, permission.id
from (values
    ('DIRECTOR', 'attendance.read_regime'),
    ('SUBDIRECTOR', 'attendance.read_regime'),
    ('ADMINISTRATIVO', 'attendance.read_regime'),
    ('PRECEPTOR', 'attendance.read_regime')
) as grants (role, code)
join permission on permission.code = grants.code;
