insert into permission (code, module, description, fixed_to_director, sensitive) values
    ('billing.apply_adjustments_without_approval', 'billing', 'Aplicar sin aprobación los descuentos, las exenciones, las notas de crédito y las anulaciones de facturas; sin este permiso la operación genera una solicitud para el Director', false, true);

insert into role_permission (role, permission_id)
select grants.role, permission.id
from (values
    ('DIRECTOR', 'billing.apply_adjustments_without_approval'),
    ('SUBDIRECTOR', 'billing.apply_adjustments_without_approval')
) as grants (role, code)
join permission on permission.code = grants.code;

insert into role_base_permission (role_id, permission_id)
select role.id, permission.id
from role_permission
join role on role.id = role_permission.role_id
join permission on permission.id = role_permission.permission_id
where permission.code = 'billing.apply_adjustments_without_approval';
