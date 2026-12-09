insert into permission (code, module, description, fixed_to_director, sensitive) values
    ('certificate.templates_preview_draft', 'certificate', 'Ver la vista previa de un borrador de plantilla de constancias, además de la versión publicada', false, false),
    ('certificate.exceptions_view_all', 'certificate', 'Ver todas las excepciones de constancias y su resumen, con la deuda de todos los alumnos, y no solo las propias', false, true);

insert into role_permission (role, permission_id)
select grants.role, permission.id
from (values
    ('DIRECTOR', 'certificate.templates_preview_draft'),
    ('DIRECTOR', 'certificate.exceptions_view_all')
) as grants (role, code)
join permission on permission.code = grants.code;
