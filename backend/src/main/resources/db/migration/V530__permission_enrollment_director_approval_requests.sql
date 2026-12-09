insert into permission (code, module, description, fixed_to_director, sensitive) values
    ('enrollment.read_director_approval_requests', 'enrollment', 'Ver las solicitudes de aprobación del Director', true, false),
    ('enrollment.decide_director_approval_request', 'enrollment', 'Aprobar o rechazar una solicitud de aprobación del Director', true, false);

insert into role_permission (role, permission_id)
select grants.role, permission.id
from (values
    ('DIRECTOR', 'enrollment.read_director_approval_requests'),
    ('DIRECTOR', 'enrollment.decide_director_approval_request')
) as grants (role, code)
join permission on permission.code = grants.code;
