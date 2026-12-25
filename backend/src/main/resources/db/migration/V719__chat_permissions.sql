insert into permission (code, module, description, fixed_to_director, sensitive) values
    ('chat.use', 'chat', 'Usar el chat interno: abrir conversaciones permitidas, escribir y leer las propias', false, false),
    ('chat.message_any_student', 'chat', 'Iniciar una conversación con cualquier alumno, sin depender de sus comisiones', false, false),
    ('chat.review_conversation', 'chat', 'Leer una conversación ajena dejando registrado el motivo', false, true);

insert into role_permission (role, permission_id)
select grants.role, permission.id
from (values
    ('DIRECTOR', 'chat.use'),
    ('SUBDIRECTOR', 'chat.use'),
    ('ADMINISTRATIVO', 'chat.use'),
    ('PRECEPTOR', 'chat.use'),
    ('DOCENTE', 'chat.use'),
    ('ALUMNO', 'chat.use'),
    ('DIRECTOR', 'chat.message_any_student'),
    ('SUBDIRECTOR', 'chat.message_any_student'),
    ('ADMINISTRATIVO', 'chat.message_any_student'),
    ('DIRECTOR', 'chat.review_conversation')
) as grants (role, code)
join permission on permission.code = grants.code;

insert into role_base_permission (role_id, permission_id)
select role.id, permission.id
from role_permission
join role on role.name = role_permission.role
join permission on permission.id = role_permission.permission_id
where permission.code in ('chat.use', 'chat.message_any_student', 'chat.review_conversation');
