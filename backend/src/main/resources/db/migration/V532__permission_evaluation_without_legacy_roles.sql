insert into permission (code, module, description, fixed_to_director, sensitive) values
    ('evaluation.read_own_section_evaluation_configs', 'evaluation', 'Ver la configuración de evaluación de las comisiones que dicta el docente', false, false),
    ('evaluation.manage_own_section_evaluation_configs', 'evaluation', 'Guardar y enviar a aprobación la configuración de evaluación de las comisiones que dicta el docente', false, false),
    ('evaluation.view_closure_as_staff', 'evaluation', 'Ver las planillas de cierre y exportarlas con la vista completa de personal, sin limitarse a las comisiones que dicta', false, false),
    ('evaluation.act_as_exam_board_staff', 'evaluation', 'Acceder a la asistencia de cualquier mesa de examen y emitir sus constancias como personal de la institución, sin ser parte del tribunal', false, false);

insert into role_permission (role, permission_id)
select grants.role, permission.id
from (values
    ('DOCENTE', 'evaluation.read_own_section_evaluation_configs'),
    ('DOCENTE', 'evaluation.manage_own_section_evaluation_configs'),
    ('PRECEPTOR', 'evaluation.view_closure_as_staff'),
    ('ADMINISTRATIVO', 'evaluation.view_closure_as_staff'),
    ('DIRECTOR', 'evaluation.view_closure_as_staff'),
    ('ADMINISTRATIVO', 'evaluation.act_as_exam_board_staff'),
    ('DIRECTOR', 'evaluation.act_as_exam_board_staff')
) as grants (role, code)
join permission on permission.code = grants.code;
