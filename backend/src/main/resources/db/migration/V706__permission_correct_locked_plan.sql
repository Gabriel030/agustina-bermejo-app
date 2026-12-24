insert into permission (code, module, description, fixed_to_director, sensitive) values
    ('academicstructure.correct_locked_plan', 'academicstructure', 'Corregir la estructura de un plan de estudios con alumnos matriculados', false, true);

insert into role_permission (role, permission_id)
select 'DIRECTOR', permission.id
from permission
where permission.code = 'academicstructure.correct_locked_plan';
