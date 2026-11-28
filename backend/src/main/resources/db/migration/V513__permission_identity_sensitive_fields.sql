insert into permission (code, module, description, fixed_to_director, sensitive) values
    ('identity.read_student_withdrawal_reason', 'identity', 'Ver el motivo de baja de un alumno', false, true),
    ('identity.read_staff_failed_login_attempts', 'identity', 'Ver los intentos fallidos de ingreso en el legajo del personal', false, true);

insert into role_permission (role, permission_id)
select grants.role, permission.id
from (values
    ('ADMINISTRATIVO', 'identity.read_student_withdrawal_reason'),
    ('DIRECTOR', 'identity.read_student_withdrawal_reason'),
    ('DIRECTOR', 'identity.read_staff_failed_login_attempts')
) as grants (role, code)
join permission on permission.code = grants.code;
