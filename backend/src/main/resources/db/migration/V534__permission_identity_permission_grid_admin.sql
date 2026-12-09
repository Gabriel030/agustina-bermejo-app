insert into permission (code, module, description, fixed_to_director, sensitive) values
    ('identity.read_permission_grid', 'identity', 'Ver el catálogo de permisos y la grilla de roles', true, false),
    ('identity.manage_permission_grid', 'identity', 'Conceder y quitar permisos en la grilla de roles', true, false),
    ('identity.read_permission_discrepancies', 'identity', 'Ver las discrepancias entre la regla vieja y la grilla y su resumen', true, false),
    ('identity.manage_permission_modes', 'identity', 'Cambiar el modo de la compuerta de permisos de un rol y módulo', true, false);

insert into role_permission (role, permission_id)
select grants.role, permission.id
from (values
    ('DIRECTOR', 'identity.read_permission_grid'),
    ('SUBDIRECTOR', 'identity.read_permission_grid'),
    ('DIRECTOR', 'identity.manage_permission_grid'),
    ('DIRECTOR', 'identity.read_permission_discrepancies'),
    ('DIRECTOR', 'identity.manage_permission_modes')
) as grants (role, code)
join permission on permission.code = grants.code;
