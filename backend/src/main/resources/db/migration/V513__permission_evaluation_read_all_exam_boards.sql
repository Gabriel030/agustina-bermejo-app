insert into permission (code, module, description, fixed_to_director, sensitive) values
    ('evaluation.read_all_exam_boards', 'evaluation', 'Ver todas las mesas de examen y sus inscriptos, sin limitarse a las mesas donde se integra el tribunal', false, false);

insert into role_permission (role, permission_id)
select grants.role, permission.id
from (values
    ('PRECEPTOR', 'evaluation.read_all_exam_boards'),
    ('ADMINISTRATIVO', 'evaluation.read_all_exam_boards'),
    ('DIRECTOR', 'evaluation.read_all_exam_boards')
) as grants (role, code)
join permission on permission.code = grants.code;
