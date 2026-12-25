do $$
declare
    orphan record;
begin
    for orphan in
        select role_permission.role, permission.code
        from role_permission
        join permission on permission.id = role_permission.permission_id
        where permission.module = 'billing'
          and role_permission.role in ('DOCENTE', 'ALUMNO')
        order by role_permission.role, permission.code
    loop
        raise notice 'E70 R4: grant billing previo sin revocar: rol=% permiso=%', orphan.role, orphan.code;
    end loop;
end $$;

insert into permission (code, module, description, fixed_to_director, sensitive) values
    ('billing.view_amounts', 'billing', 'Ver los importes de cuotas, matrículas y aranceles en las pantallas académicas', false, false),
    ('catalog.view_prices_when_billing_off', 'catalog', 'Ver los precios del catálogo cuando la facturación está apagada', false, false),
    ('billing.read_payment_standing_all', 'billing', 'Ver la situación de pago de cualquier inscripción, sin limitarse a las comisiones y cohortes que tiene asignadas', false, false);

insert into role_permission (role, permission_id)
select grants.role, permission.id
from (values
    ('DIRECTOR', 'billing.view_amounts'),
    ('SUBDIRECTOR', 'billing.view_amounts'),
    ('ADMINISTRATIVO', 'billing.view_amounts'),
    ('DOCENTE', 'billing.view_amounts'),
    ('ALUMNO', 'billing.view_amounts'),
    ('DIRECTOR', 'catalog.view_prices_when_billing_off'),
    ('SUBDIRECTOR', 'catalog.view_prices_when_billing_off'),
    ('ADMINISTRATIVO', 'catalog.view_prices_when_billing_off'),
    ('PRECEPTOR', 'catalog.view_prices_when_billing_off'),
    ('DOCENTE', 'catalog.view_prices_when_billing_off'),
    ('DIRECTOR', 'billing.read_payment_standing_all'),
    ('SUBDIRECTOR', 'billing.read_payment_standing_all'),
    ('ADMINISTRATIVO', 'billing.read_payment_standing_all')
) as grants (role, code)
join permission on permission.code = grants.code;

insert into role_base_permission (role_id, permission_id)
select role.id, permission.id
from role_permission
join role on role.id = role_permission.role_id
join permission on permission.id = role_permission.permission_id
where permission.code in ('billing.view_amounts', 'catalog.view_prices_when_billing_off', 'billing.read_payment_standing_all');
