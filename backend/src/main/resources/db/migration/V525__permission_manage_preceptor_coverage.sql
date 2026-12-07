insert into permission (code, module, description, fixed_to_director, sensitive) values
    ('academicstructure.manage_preceptor_coverage', 'academicstructure', 'Ver las comisiones y cohortes sin preceptor activo y reasignarlas en lote a un preceptor activo', false, false);

insert into role_permission (role, permission_id)
select grants.role, permission.id
from (values
    ('DIRECTOR', 'academicstructure.manage_preceptor_coverage'),
    ('ADMINISTRATIVO', 'academicstructure.manage_preceptor_coverage')
) as grants (role, code)
join permission on permission.code = grants.code;
