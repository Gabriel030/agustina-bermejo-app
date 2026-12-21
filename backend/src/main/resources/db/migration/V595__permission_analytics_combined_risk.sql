insert into permission (code, module, description, fixed_to_director, sensitive) values
    ('analytics.read_combined_risk', 'analytics', 'Ver el riesgo combinado de alumnos', false, false);

insert into role_permission (role, permission_id)
select grants.role, permission.id
from (values
    ('DIRECTOR', 'analytics.read_combined_risk'),
    ('SUBDIRECTOR', 'analytics.read_combined_risk')
) as grants (role, code)
join permission on permission.code = grants.code;
