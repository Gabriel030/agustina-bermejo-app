insert into role_permission (role, permission_id)
select grants.role, permission.id
from (values
    ('DIRECTOR', 'academicstructure.manage_holidays'),
    ('DIRECTOR', 'academicstructure.delete_holiday')
) as grants (role, code)
join permission on permission.code = grants.code
where not exists (
    select 1 from role_permission existing
    where existing.role = grants.role and existing.permission_id = permission.id
);
