insert into permission (code, module, description, fixed_to_director, sensitive) values
    ('platform.read_backup_status', 'platform', 'Ver el estado de las copias de seguridad', false, false),
    ('platform.read_my_payment_methods', 'platform', 'Ver los medios de pago habilitados del instituto desde el autoservicio', false, false);

insert into role_permission (role, permission_id)
select grants.role, permission.id
from (values
    ('DIRECTOR', 'platform.read_backup_status'),
    ('DIRECTOR', 'platform.read_my_payment_methods'),
    ('ADMINISTRATIVO', 'platform.read_my_payment_methods'),
    ('PRECEPTOR', 'platform.read_my_payment_methods'),
    ('DOCENTE', 'platform.read_my_payment_methods')
) as grants (role, code)
join permission on permission.code = grants.code;
