insert into permission (code, module, description, fixed_to_director, sensitive) values
    ('menu.show_enrollment_applications', 'menu', 'Ver «Solicitudes de ingreso» en el menú', false, false),
    ('menu.show_graduation_verification', 'menu', 'Ver «Egresos por verificar» en el menú', false, false),
    ('menu.show_my_sections', 'menu', 'Ver «Mis comisiones» en el menú', false, false),
    ('menu.show_take_attendance', 'menu', 'Ver «Tomar asistencia» en el menú', false, false),
    ('menu.show_course_offering', 'menu', 'Ver «Ciclos y comisiones» en el menú', false, false),
    ('menu.show_evaluation_schemes', 'menu', 'Ver «Esquemas de evaluación» en el menú', false, false),
    ('menu.show_preceptor_coverage', 'menu', 'Ver «Cobertura de preceptores» en el menú', false, false),
    ('menu.show_institute_settings', 'menu', 'Ver «Ajustes del instituto» en el menú', false, false),
    ('menu.show_debt_exception_certificates', 'menu', 'Ver «Constancia por excepción de deuda» en el menú', false, false),
    ('menu.show_approval_rules', 'menu', 'Ver «Reglas de aprobación» en el menú', false, false),
    ('menu.show_academic_management', 'menu', 'Ver «Carreras y materias» en el menú', false, false);

insert into role_permission (role, permission_id)
select grants.role, permission.id
from (values
    ('ADMINISTRATIVO', 'menu.show_enrollment_applications'),
    ('SUBDIRECTOR', 'menu.show_enrollment_applications'),
    ('PRECEPTOR', 'menu.show_enrollment_applications'),
    ('ADMINISTRATIVO', 'menu.show_graduation_verification'),
    ('SUBDIRECTOR', 'menu.show_graduation_verification'),
    ('DOCENTE', 'menu.show_my_sections'),
    ('DOCENTE', 'menu.show_take_attendance'),
    ('DIRECTOR', 'menu.show_course_offering'),
    ('PRECEPTOR', 'menu.show_course_offering'),
    ('DIRECTOR', 'menu.show_evaluation_schemes'),
    ('DIRECTOR', 'menu.show_preceptor_coverage'),
    ('ADMINISTRATIVO', 'menu.show_preceptor_coverage'),
    ('DIRECTOR', 'menu.show_institute_settings'),
    ('DIRECTOR', 'menu.show_debt_exception_certificates'),
    ('ADMINISTRATIVO', 'menu.show_debt_exception_certificates'),
    ('DIRECTOR', 'menu.show_approval_rules'),
    ('SUBDIRECTOR', 'menu.show_approval_rules'),
    ('DIRECTOR', 'menu.show_academic_management'),
    ('ADMINISTRATIVO', 'menu.show_academic_management'),
    ('SUBDIRECTOR', 'menu.show_academic_management')
) as grants (role, code)
join permission on permission.code = grants.code;

insert into role_base_permission (role_id, permission_id)
select role.id, permission.id
from role_permission
join role on role.id = role_permission.role_id
join permission on permission.id = role_permission.permission_id
where permission.module = 'menu';
