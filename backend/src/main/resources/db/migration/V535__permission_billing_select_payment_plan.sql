insert into permission (code, module, description, fixed_to_director, sensitive) values
    ('billing.select_payment_plan', 'billing', 'Elegir el plan de pago de una inscripción en nombre del alumno', false, false);

insert into role_permission (role, permission_id)
select grants.role, permission.id
from (values
    ('ADMINISTRATIVO', 'billing.select_payment_plan'),
    ('DIRECTOR', 'billing.select_payment_plan')
) as grants (role, code)
join permission on permission.code = grants.code;
