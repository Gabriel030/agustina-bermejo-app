insert into permission (code, module, description, fixed_to_director, sensitive) values
    ('billing.apply_refunds_and_debt_blocks_without_approval', 'billing', 'Aplicar sin aprobación los reembolsos y las excepciones al bloqueo por deuda; sin este permiso la operación genera una solicitud para el Director', false, true),
    ('billing.register_backdated_cash_payment', 'billing', 'Registrar pagos en efectivo con fecha de más de 5 días atrás, indicando el motivo', false, true);

insert into role_permission (role, permission_id)
select grants.role, permission.id
from (values
    ('DIRECTOR', 'billing.apply_refunds_and_debt_blocks_without_approval'),
    ('SUBDIRECTOR', 'billing.apply_refunds_and_debt_blocks_without_approval'),
    ('DIRECTOR', 'billing.register_backdated_cash_payment')
) as grants (role, code)
join permission on permission.code = grants.code;

insert into role_base_permission (role_id, permission_id)
select role.id, permission.id
from role_permission
join role on role.id = role_permission.role_id
join permission on permission.id = role_permission.permission_id
where permission.code in ('billing.apply_refunds_and_debt_blocks_without_approval', 'billing.register_backdated_cash_payment');
