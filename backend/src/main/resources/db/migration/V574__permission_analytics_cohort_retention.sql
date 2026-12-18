insert into permission (code, module, description, fixed_to_director, sensitive) values
    ('analytics.read_cohort_retention', 'analytics', 'Ver la retención por cohorte', false, false);

insert into role_permission (role, permission_id)
select grants.role, permission.id
from (values
    ('DIRECTOR', 'analytics.read_cohort_retention'),
    ('ADMINISTRATIVO', 'analytics.read_cohort_retention')
) as grants (role, code)
join permission on permission.code = grants.code;
