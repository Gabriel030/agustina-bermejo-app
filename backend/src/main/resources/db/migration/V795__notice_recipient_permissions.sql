insert into permission (code, module, description, fixed_to_director, sensitive) values
    ('notice.director_approvals', 'notice', 'Recibir avisos de pedidos que esperan decisión de Dirección', false, false),
    ('notice.evaluation_config_supervision', 'notice', 'Recibir avisos sobre la configuración de evaluaciones de las comisiones', false, false),
    ('notice.discount_supervision', 'notice', 'Recibir avisos sobre descuentos', false, false),
    ('notice.payment_proof_secretariat', 'notice', 'Recibir avisos de comprobantes de transferencia por revisar', false, false),
    ('notice.graduation_supervision', 'notice', 'Recibir avisos de solicitudes de egreso', false, false),
    ('notice.enrollment_secretariat', 'notice', 'Recibir avisos de solicitudes de ingreso aprobadas', false, false),
    ('notice.collection_supervision', 'notice', 'Recibir avisos de cobranza', false, false),
    ('notice.payment_reversal_supervision', 'notice', 'Recibir avisos de contracargos', false, false),
    ('notice.billing_run_supervision', 'notice', 'Recibir avisos de las corridas de facturación', false, false),
    ('notice.holiday_calendar_administration', 'notice', 'Recibir avisos de feriados sin cargar', false, false),
    ('notice.closure_secretariat', 'notice', 'Recibir avisos de cierres de comisión para secretaría', false, false),
    ('notice.term_closure_supervision', 'notice', 'Recibir avisos de supervisión de cierres y mesas de examen', false, false),
    ('notice.certificate_exception_secretariat', 'notice', 'Recibir avisos de excepciones de constancias', false, false),
    ('notice.grade_publication_authorization', 'notice', 'Recibir avisos de notas que esperan autorización para publicarse', false, false),
    ('notice.plan_transition_supervision', 'notice', 'Recibir avisos de cambios de plan de estudios', false, false),
    ('notice.preceptor_withdrawn', 'notice', 'Recibir avisos de preceptores dados de baja', false, false),
    ('notice.preceptor_coverage_expired', 'notice', 'Recibir avisos de coberturas de preceptor vencidas', false, false);

insert into role_permission (role, permission_id)
select grants.role, permission.id
from (values
    ('DIRECTOR', 'notice.director_approvals'),
    ('DIRECTOR', 'notice.evaluation_config_supervision'),
    ('ADMINISTRATIVO', 'notice.evaluation_config_supervision'),
    ('SUBDIRECTOR', 'notice.evaluation_config_supervision'),
    ('DIRECTOR', 'notice.discount_supervision'),
    ('ADMINISTRATIVO', 'notice.payment_proof_secretariat'),
    ('ADMINISTRATIVO', 'notice.graduation_supervision'),
    ('SUBDIRECTOR', 'notice.graduation_supervision'),
    ('DIRECTOR', 'notice.graduation_supervision'),
    ('ADMINISTRATIVO', 'notice.enrollment_secretariat'),
    ('SUBDIRECTOR', 'notice.enrollment_secretariat'),
    ('PRECEPTOR', 'notice.enrollment_secretariat'),
    ('DIRECTOR', 'notice.collection_supervision'),
    ('ADMINISTRATIVO', 'notice.collection_supervision'),
    ('SUBDIRECTOR', 'notice.collection_supervision'),
    ('DIRECTOR', 'notice.payment_reversal_supervision'),
    ('ADMINISTRATIVO', 'notice.payment_reversal_supervision'),
    ('SUBDIRECTOR', 'notice.payment_reversal_supervision'),
    ('DIRECTOR', 'notice.billing_run_supervision'),
    ('ADMINISTRATIVO', 'notice.billing_run_supervision'),
    ('SUBDIRECTOR', 'notice.billing_run_supervision'),
    ('ADMINISTRATIVO', 'notice.holiday_calendar_administration'),
    ('SUBDIRECTOR', 'notice.holiday_calendar_administration'),
    ('ADMINISTRATIVO', 'notice.closure_secretariat'),
    ('SUBDIRECTOR', 'notice.closure_secretariat'),
    ('DIRECTOR', 'notice.term_closure_supervision'),
    ('ADMINISTRATIVO', 'notice.term_closure_supervision'),
    ('SUBDIRECTOR', 'notice.term_closure_supervision'),
    ('ADMINISTRATIVO', 'notice.certificate_exception_secretariat'),
    ('SUBDIRECTOR', 'notice.certificate_exception_secretariat'),
    ('DIRECTOR', 'notice.grade_publication_authorization'),
    ('SUBDIRECTOR', 'notice.grade_publication_authorization'),
    ('DIRECTOR', 'notice.plan_transition_supervision'),
    ('ADMINISTRATIVO', 'notice.plan_transition_supervision'),
    ('DIRECTOR', 'notice.preceptor_withdrawn'),
    ('ADMINISTRATIVO', 'notice.preceptor_withdrawn'),
    ('SUBDIRECTOR', 'notice.preceptor_withdrawn'),
    ('DIRECTOR', 'notice.preceptor_coverage_expired'),
    ('ADMINISTRATIVO', 'notice.preceptor_coverage_expired')
) as grants (role, code)
join permission on permission.code = grants.code;

insert into role_base_permission (role_id, permission_id)
select role.id, permission.id
from role_permission
join role on role.id = role_permission.role_id
join permission on permission.id = role_permission.permission_id
where permission.module = 'notice';
