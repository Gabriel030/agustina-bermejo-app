insert into permission (code, module, description, fixed_to_director, sensitive) values
    ('onboarding.read_setup_status', 'onboarding', 'Ver qué pasos de la configuración inicial del instituto ya están hechos', false, false);

insert into role_permission (role, permission_id)
select grants.role, permission.id
from (values
    ('DIRECTOR', 'onboarding.read_setup_status'),
    ('ADMINISTRATIVO', 'onboarding.read_setup_status'),
    ('PRECEPTOR', 'onboarding.read_setup_status')
) as grants (role, code)
join permission on permission.code = grants.code;
