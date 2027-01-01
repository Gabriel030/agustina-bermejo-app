insert into permission (code, module, description, fixed_to_director, sensitive, director_irrevocable) values
    ('identity.assign_roles', 'identity', 'Cambiar los roles de una persona del personal', true, true, true);

insert into role_permission (role, permission_id)
select 'DIRECTOR', permission.id
from permission
where permission.code = 'identity.assign_roles';

insert into role_base_permission (role_id, permission_id)
select role.id, permission.id
from role, permission
where role.name = 'DIRECTOR'
  and permission.code = 'identity.assign_roles';
