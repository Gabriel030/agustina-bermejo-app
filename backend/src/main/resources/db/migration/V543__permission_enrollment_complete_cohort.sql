insert into permission (code, module, description, fixed_to_director, sensitive) values
    ('enrollment.complete_program_enrollment_cohort', 'enrollment', 'Completar la cohorte faltante de la inscripción de un alumno a una carrera, con la sugerencia según su fecha de inscripción', false, false);

insert into role_permission (role, permission_id)
select grants.role, permission.id
from (values
    ('ADMINISTRATIVO', 'enrollment.complete_program_enrollment_cohort'),
    ('DIRECTOR', 'enrollment.complete_program_enrollment_cohort')
) as grants (role, code)
join permission on permission.code = grants.code;
