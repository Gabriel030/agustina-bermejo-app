insert into permission (code, module, description, fixed_to_director, sensitive) values
    ('billing.manage_mirror_external_payer', 'billing', 'Marcar y quitar la marca de alumno que paga por fuera y ver su historial', false, false),
    ('billing.read_mirror_external_payer_status', 'billing', 'Ver si un alumno figura como que paga por fuera, sin motivo ni historial', false, false);

insert into role_permission (role, permission_id)
select grants.role, permission.id
from (values
    ('DIRECTOR', 'billing.manage_mirror_external_payer'),
    ('ADMINISTRATIVO', 'billing.manage_mirror_external_payer'),
    ('DIRECTOR', 'billing.read_mirror_external_payer_status'),
    ('ADMINISTRATIVO', 'billing.read_mirror_external_payer_status'),
    ('PRECEPTOR', 'billing.read_mirror_external_payer_status')
) as grants (role, code)
join permission on permission.code = grants.code;
