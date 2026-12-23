insert into permission (code, module, description, fixed_to_director, sensitive) values
    ('billing.end_mirror_external_payer', 'billing', 'Quitar la marca de alumno que paga por fuera', false, false);

insert into role_permission (role, permission_id)
select 'DIRECTOR', permission.id
from permission
where permission.code = 'billing.end_mirror_external_payer';
