\set ON_ERROR_STOP off
\pset null '(null)'
set default_transaction_read_only = on;
select to_regclass('flyway_schema_history') is not null as has_history \gset
\if :has_history
select coalesce(max(version::int), 0) as current_version from flyway_schema_history where success and version ~ '^[0-9]+$' \gset
\else
\set current_version 0
\endif
\echo ===== Diagnostico de solo lectura previo a las migraciones pendientes (V111 hasta la ultima) =====
\echo Version actual de la base: :current_version
\echo Cada bloque [V<n>] corre solo si la migracion V<n> todavia no esta aplicada (version actual < n); los bloques de migraciones ya aplicadas se omiten.
\echo Los bloques [V470] corren siempre y van al final: los lee SectionScheduleSlotExcludeMigrationTest.
\echo Cada consulta corre en su propia sentencia (sin transaccion): un error aislado no invalida las siguientes.

select :current_version < 111 as run_block \gset
\if :run_block
\echo
\echo [V111] Avisos de cobranza PROPOSED o SCHEDULED (la migracion ABORTA si hay filas): 'Hay una propuesta o version programada de Avisos de cobranza...'
select id, scope, status from configuration_version where scope = 'COLLECTION_REMINDERS' and status in ('PROPOSED', 'SCHEDULED') order by id;
\endif

select :current_version < 123 as run_block \gset
\if :run_block
\echo
\echo [V123] Asientos de cuenta corriente con payment_id que no esta en payment (la migracion ABORTA): 'V123 aborted: N current account entr(ies) point to a payment...'
select count(*) as entries_pointing_to_legacy_payments from current_account_entry e
where e.payment_id is not null
  and not exists (select 1 from payment p where p.id = e.payment_id and p.student_current_account_id = e.student_current_account_id);
\endif

select :current_version < 123 as run_block \gset
\if :run_block
\echo [DESTRUCTIVO] [V123] Pagos legacy que V123 DESCARTA (tabla legacy_payment se borra sin backfill):
select count(*) as legacy_payment_rows, coalesce(sum(amount), 0) as legacy_payment_total from legacy_payment;
\endif

select :current_version < 130 as run_block \gset
\if :run_block
\echo
\echo [V130] Comprobantes de transferencia con payment_id que no esta en payment (la migracion ABORTA): 'V130 aborted: N bank transfer receipt(s)...'
select count(*) as receipts_pointing_to_legacy_payments from bank_transfer_receipt r
where r.payment_id is not null and not exists (select 1 from payment p where p.id = r.payment_id);
\endif

select :current_version < 132 as run_block \gset
\if :run_block
\echo
\echo [V132] Becas legacy ACTIVE (la migracion ABORTA): 'Cannot drop the legacy scholarship tables while ACTIVE legacy scholarships exist...'
select status, count(*) as scholarships from scholarship group by status order by status;
\endif

select :current_version < 132 as run_block \gset
\if :run_block
\echo [DESTRUCTIVO] [V132] Becas legacy NO activas que V132 DESCARTA junto con sus cuotas:
select count(*) as scholarship_installments from scholarship_installment;
\endif

select :current_version < 139 as run_block \gset
\if :run_block
\echo
\echo [V139] Canjes de promocion con plan abierto y cuotas pendientes (la migracion ABORTA): 'Cannot drop the legacy promotion tables: N redemption(s)...'
select count(*) as redemptions_with_pending_installments
from promotion_redemption r
join payment_plan_selection s on s.id = r.payment_plan_selection_id
join promotion_benefit b on b.promotion_id = r.promotion_id
where s.effective_to is null
  and b.invoice_scope_count is not null
  and b.invoice_scope_count > (select count(*)
                               from invoice_discount d
                               join invoice_line l on l.id = d.invoice_line_id
                               join invoice i on i.id = l.invoice_id
                               join student_current_account a on a.id = i.student_current_account_id
                               where d.discount_type = 'PROMOTION'
                                 and d.student_discount_id = b.id
                                 and i.document_status <> 'DISCARDED'
                                 and a.student_id = coalesce((select pe.student_id from program_enrollment pe where pe.id = s.program_enrollment_id),
                                                             (select ce.student_id from course_enrollment ce where ce.id = s.course_enrollment_id)));
\endif

select :current_version < 139 as run_block \gset
\if :run_block
\echo [DESTRUCTIVO] [V139] Promociones legacy que V139 DESCARTA:
select (select count(*) from promotion) as promotions, (select count(*) from promotion_redemption) as redemptions;
\endif

select :current_version < 146 as run_block \gset
\if :run_block
\echo
\echo [V146] CONFLICTO V132/V139 -> V146 (la migracion ABORTA): 'invoice_discount has N row(s) without student_discount_id; link or remove them before enforcing D-199'
\echo         V132 y V139 ponen student_discount_id = null y ninguna migracion lo rellena; V146 exige NOT NULL. Cualquier fila en invoice_discount lo dispara.
select discount_type, count(*) as rows_total, count(*) filter (where student_discount_id is null) as rows_without_student_discount
from invoice_discount group by discount_type order by discount_type;
\endif

select :current_version < 160 as run_block \gset
\if :run_block
\echo
\echo [DESTRUCTIVO] [V160] Inscripciones cuyo payment_status se copia a enrollment_payment_standing y se BORRA de la inscripcion (irreversible); last_closed_month = mes anterior a la fecha de migracion:
select 'program_enrollment' as source, payment_status, count(*) from program_enrollment group by payment_status
union all
select 'course_enrollment', payment_status, count(*) from course_enrollment group by payment_status order by 1, 2;
\endif

select :current_version < 172 as run_block \gset
\if :run_block
\echo
\echo [DESTRUCTIVO] [V172] Calificaciones duplicadas que V172 BORRA (conserva el id mayor) por inscripcion + tipo + secuencia:
select 'program' as target, program_section_enrollment_id as enrollment_id, type, sequence_number,
       count(*) as copies, count(*) - 1 as rows_deleted,
       array_agg(id order by id) as ids, array_agg(score order by id) as scores, array_agg(exam_board_id order by id) as exam_boards
from grade_item where program_section_enrollment_id is not null
group by program_section_enrollment_id, type, sequence_number having count(*) > 1
union all
select 'course', course_section_enrollment_id, type, sequence_number,
       count(*), count(*) - 1, array_agg(id order by id), array_agg(score order by id), array_agg(exam_board_id order by id)
from grade_item where course_section_enrollment_id is not null
group by course_section_enrollment_id, type, sequence_number having count(*) > 1
order by 1, 2, 3, 4;
\endif

select :current_version < 172 as run_block \gset
\if :run_block
\echo [DESTRUCTIVO] [V172] Total de filas de grade_item que se borraran (cero esperado):
select coalesce(sum(copies - 1), 0) as grade_items_to_delete from (
    select count(*) as copies from grade_item where program_section_enrollment_id is not null
    group by program_section_enrollment_id, type, coalesce(sequence_number, -1) having count(*) > 1
    union all
    select count(*) from grade_item where course_section_enrollment_id is not null
    group by course_section_enrollment_id, type, coalesce(sequence_number, -1) having count(*) > 1) d;
\endif

select :current_version < 174 as run_block \gset
\if :run_block
\echo
\echo [DESTRUCTIVO] [V174/V176] Periodos (term) con fechas que la migracion INVENTA (no aborta; revisar que las fechas resultantes sean aceptables):
\echo   enrollment_start nulo -> start_date, o now() (la fecha de migracion); enrollment_end nulo o anterior al inicio -> end_date, o start_date + 1 anio.
\echo   start_date nulo -> enrollment_start o now(); end_date nulo o anterior al inicio -> enrollment_end o start_date + 1 anio.
select id, type, year_number, description, start_date, end_date, enrollment_start, enrollment_end,
       (enrollment_start is null) as will_invent_enrollment_start,
       (enrollment_end is null or enrollment_end < enrollment_start) as will_invent_or_fix_enrollment_end,
       (start_date is null) as will_invent_start_date,
       (end_date is null or end_date < start_date) as will_invent_or_fix_end_date
from term
where enrollment_start is null or enrollment_end is null or enrollment_end < enrollment_start
   or start_date is null or end_date is null or end_date < start_date
order by id;
\endif

select :current_version < 180 as run_block \gset
\if :run_block
\echo
\echo [DESTRUCTIVO] [V180] Feriados: todos quedan con type = NATIONAL y name = description (no aborta). Revisar si hay feriados provinciales o locales cargados:
select count(*) as holidays, min(date) as first_date, max(date) as last_date from holiday;
\endif

select :current_version < 179 as run_block \gset
\if :run_block
\echo
\echo [DESTRUCTIVO] [V179] Comisiones a las que se les rellena shift (segun el primer horario; sin horario queda MORNING) y code (segun tipo y anio del periodo). No aborta; son datos derivados:
select count(*) as sections from subject_section;
\endif

select :current_version < 209 as run_block \gset
\if :run_block
\echo
\echo [V209/V210] CHECK de enums (la migracion ABORTA si hay valores fuera del enum de Java; no hay filas en la salida si todo esta bien). Se omiten tablas o columnas que la base aun no tiene. Cada fila: tabla, columna, valor, cantidad:
do $$
declare
  spec record;
  found record;
begin
  for spec in
    select * from (values
      ('academic_offering_cycle', 'status', array['APPROVED', 'CLOSED', 'DRAFT', 'PENDING_APPROVAL', 'REJECTED', 'SUSPENDED']),
      ('academic_offering_cycle', 'teaching_mode', array['HYBRID', 'IN_PERSON', 'ONLINE']),
      ('announcement', 'audience_key', array['ABSENCES', 'ALL', 'EXAM_FAILED', 'EXAM_MISSING', 'EXAM_PASSED', 'FAILED_COURSE', 'FINAL_FAILED', 'FINAL_PASSED', 'MUST_TAKE_FINAL', 'PASSED', 'PROMOTED', 'TP_FAILED', 'TP_MISSING', 'TP_PASSED']),
      ('announcement', 'audience_quantifier', array['ALL', 'ANY']),
      ('announcement', 'category', array['ADMIN', 'EVALUATION', 'MATERIAL', 'REMINDER', 'SCHEDULING']),
      ('announcement', 'status', array['SCHEDULED', 'SENT']),
      ('approved_subjects_certificate', 'recipient_type', array['EMPLOYER', 'HEALTH_INSURANCE', 'OTHER', 'STUDENT_TRANSPORT']),
      ('approved_subjects_certificate', 'status', array['EXPIRED', 'REVOKED', 'VALID']),
      ('attendance', 'status', array['ABSENT', 'JUSTIFICATION_PENDING', 'JUSTIFIED', 'LATE', 'PRESENT']),
      ('attendance_change_request', 'previous_status', array['ABSENT', 'JUSTIFICATION_PENDING', 'JUSTIFIED', 'LATE', 'PRESENT']),
      ('attendance_change_request', 'requested_status', array['ABSENT', 'JUSTIFICATION_PENDING', 'JUSTIFIED', 'LATE', 'PRESENT']),
      ('attendance_change_request', 'status', array['APPROVED', 'PENDING', 'REJECTED']),
      ('attendance_correction', 'corrected_status', array['ABSENT', 'JUSTIFICATION_PENDING', 'JUSTIFIED', 'LATE', 'PRESENT']),
      ('attendance_correction', 'previous_status', array['ABSENT', 'JUSTIFICATION_PENDING', 'JUSTIFIED', 'LATE', 'PRESENT']),
      ('authorization_request', 'operation_type', array['ACQUIRE_COHORT_PROMOTION', 'ALLOCATE_ACCOUNT_CREDIT', 'APPROVE_BANK_TRANSFER_RECEIPT_PAYMENT', 'APPROVE_DRAFT_INVOICES', 'APPROVE_PENDING_BANK_TRANSFER_PAYMENT', 'CANCEL_CONFIGURATION_VERSION', 'CANCEL_INVOICE', 'CANCEL_INVOICES_AFTER_WITHDRAWAL', 'CANCEL_MONTHLY_RUN_INVOICES', 'CANCEL_PRICE_VERSION', 'CHANGE_BILLING_CONFIGURATION', 'CHANGE_COURSE_EDITION_PRICES', 'CHANGE_ENROLLMENT_BILLING_TEMPLATE', 'CHANGE_PRICE', 'CLOSE_DISCOUNT_DEFINITION', 'COMPLETE_REFUND', 'CREATE_DISCOUNT_DEFINITION', 'CREATE_LATE_PAYMENT_SETTINGS', 'DISCARD_ANNUAL_UPFRONT_REQUEST', 'FAIL_REFUND', 'GRANT_DEBT_BLOCK_EXCEPTION', 'GRANT_ENROLLMENT_FEE_EXEMPTION', 'GRANT_STUDENT_DISCOUNT', 'ISSUE_CREDIT_NOTE', 'ISSUE_INVOICE', 'ISSUE_LATE_FEE_CORRECTION_CREDIT_NOTE', 'ISSUE_LATE_FEE_DEBIT_NOTE', 'ISSUE_REFUND', 'REGISTER_ANNUAL_UPFRONT_CASH_PAYMENT', 'REGISTER_CHARGEBACK', 'REGISTER_GATEWAY_PAYMENT', 'REGISTER_PAYMENT', 'REJECT_PENDING_BANK_TRANSFER_PAYMENT', 'REQUEST_ANNUAL_UPFRONT', 'REVERSE_CHARGEBACK', 'REVOKE_BANK_TRANSFER_APPROVAL', 'REVOKE_ENROLLMENT_FEE_EXEMPTION', 'REVOKE_STUDENT_DISCOUNT', 'SUBMIT_BANK_TRANSFER_RECEIPT', 'UNDO_ACCOUNT_CREDIT_ALLOCATION']),
      ('authorization_request', 'required_permission', array['billing.decide_authorization_request']),
      ('authorization_request_status_change', 'event', array['APPROVE', 'EXPIRE', 'OPEN', 'REJECT', 'WITHDRAW']),
      ('authorization_request_status_change', 'from_status', array['APPROVED', 'EXPIRED', 'PENDING', 'REJECTED', 'WITHDRAWN']),
      ('authorization_request_status_change', 'to_status', array['APPROVED', 'EXPIRED', 'PENDING', 'REJECTED', 'WITHDRAWN']),
      ('bank_transfer_receipt', 'declared_amount_currency', array['ARS', 'USD']),
      ('bank_transfer_receipt', 'status', array['APPLIED_TO_DEBT', 'APPROVED', 'PENDING_REVIEW', 'REJECTED']),
      ('batch_execution_log', 'status', array['FAILED', 'PARTIAL_FAILURE', 'SUCCESS']),
      ('billing_run', 'step', array['ACCOUNT_CONSISTENCY', 'ACCOUNT_CREDIT_ALLOCATION', 'ADVANCE_ENROLLMENT_FEE_EXPIRY', 'ANNUAL_UPFRONT_EXPIRY', 'COLLECTIONS_SNAPSHOT', 'COLLECTION_REMINDER_PLANNING', 'ENROLLMENT_BILLING_COMPLIANCE', 'GATEWAY_SYNC', 'LATE_FEE_ACCRUAL', 'LATE_FEE_WITHDRAWAL_CORRECTION', 'OVERDUE_DETECTION', 'TERM_END_WITHDRAWAL']),
      ('billing_run_item', 'subject_type', array['ANNUAL_UPFRONT_REQUEST', 'COURSE_ENROLLMENT', 'CURRENT_ACCOUNT', 'INVOICE', 'LATE_FEE_CHARGE', 'PROGRAM_ENROLLMENT', 'STUDENT']),
      ('campaign', 'kind', array['COHORT_ENTRY', 'COHORT_PROMOTION']),
      ('campaign', 'status', array['ACTIVE', 'DRAFT', 'ENDED']),
      ('campaign_channel', 'channel', array['ACADEMIC_OFFER', 'COMMUNICATION', 'PROSPECT_CARD']),
      ('campaign_enrollment_reservation', 'currency', array['ARS', 'USD']),
      ('certificate_exception_approval', 'kind', array['COURSE', 'PROGRAM']),
      ('certificate_exception_approval', 'organism_kind', array['CONSUMER_DEFENSE', 'COURT', 'EDUCATION_MINISTRY', 'OTHER']),
      ('certificate_exception_approval', 'status', array['APPROVED', 'CONSUMED', 'EXPIRED', 'PENDING', 'REJECTED', 'WITHDRAWN']),
      ('certificate_exception_status_change', 'event', array['APPROVE', 'CONSUME', 'DIRECT_APPROVE', 'EXPIRE', 'REJECT', 'REQUEST', 'WITHDRAW']),
      ('certificate_exception_status_change', 'from_status', array['APPROVED', 'CONSUMED', 'EXPIRED', 'PENDING', 'REJECTED', 'WITHDRAWN']),
      ('certificate_exception_status_change', 'to_status', array['APPROVED', 'CONSUMED', 'EXPIRED', 'PENDING', 'REJECTED', 'WITHDRAWN']),
      ('certificate_issuance', 'type', array['APPROVED_SUBJECTS', 'REGULAR_STUDENT']),
      ('certificate_template', 'document_type', array['APPROVED_SUBJECTS_CERTIFICATE', 'EXAM_CERTIFICATE', 'EXAM_REGISTRATION_CERTIFICATE', 'REGULAR_STUDENT_CERTIFICATE', 'REPORT']),
      ('certificate_template', 'kind', array['COURSE', 'PROGRAM']),
      ('certificate_template_image', 'purpose', array['LOGO', 'SIGNATURE']),
      ('certificate_template_version', 'status', array['DRAFT', 'PUBLISHED']),
      ('chargeback', 'amount_currency', array['ARS', 'USD']),
      ('class_session', 'status', array['CANCELED', 'HELD', 'SCHEDULED']),
      ('classroom', 'status', array['ACTIVE', 'DELETED', 'INACTIVE']),
      ('commission_closure', 'coursework_rounding', array['HALF_POINT', 'NEAREST_INTEGER', 'NONE', 'UP_TO_INTEGER']),
      ('commission_closure_reminder', 'section_kind', array['COURSE', 'PROGRAM']),
      ('configuration_version_status_change', 'event', array['APPROVE_FOR_FUTURE', 'APPROVE_FOR_TODAY', 'CANCEL', 'EXPIRE', 'PROPOSE', 'PUBLISH_FOR_FUTURE', 'PUBLISH_FOR_TODAY', 'REACH_START', 'REJECT', 'SUPERSEDE', 'WITHDRAW']),
      ('configuration_version_status_change', 'from_status', array['CANCELLED', 'EFFECTIVE', 'EXPIRED', 'PROPOSED', 'REJECTED', 'SCHEDULED', 'SUPERSEDED', 'WITHDRAWN']),
      ('configuration_version_status_change', 'to_status', array['CANCELLED', 'EFFECTIVE', 'EXPIRED', 'PROPOSED', 'REJECTED', 'SCHEDULED', 'SUPERSEDED', 'WITHDRAWN']),
      ('course', 'catalog_area', array['BUSINESS_ADMINISTRATION', 'DESIGN', 'HEALTH', 'LANGUAGES_AND_COMMUNICATION', 'SOCIAL_SCIENCES', 'TECHNOLOGY']),
      ('course', 'status', array['ACTIVE', 'DELETED', 'INACTIVE']),
      ('course', 'teaching_mode', array['HYBRID', 'IN_PERSON', 'ONLINE']),
      ('course_enrollment', 'status', array['APPROVAL_PENDING', 'APPROVED', 'ENROLLED', 'FAILED', 'IN_PROGRESS', 'REGULAR', 'WAITLISTED', 'WAITLIST_EXPIRED', 'WITHDRAWN']),
      ('course_section', 'status', array['ACTIVE', 'DELETED', 'INACTIVE']),
      ('course_section_enrollment', 'status', array['APPROVAL_PENDING', 'APPROVED', 'ENROLLED', 'FAILED', 'IN_PROGRESS', 'REGULAR', 'WAITLISTED', 'WAITLIST_EXPIRED', 'WITHDRAWN']),
      ('course_section_instructor', 'role', array['ASSISTANT', 'GUEST', 'LAB', 'LEAD', 'PRACTICAL']),
      ('course_subject', 'curricular_term', array['ANNUAL', 'FIRST', 'SECOND']),
      ('course_subject', 'status', array['ACTIVE', 'DELETED', 'INACTIVE']),
      ('course_subject', 'subject_recurrence', array['ANNUAL', 'PROMOTIONAL']),
      ('course_subject_prerequisite', 'requirement_type', array['APPROVED', 'NOT_REQUIRED', 'PASSED_COURSEWORK']),
      ('course_withdrawal_request', 'status', array['CANCELLED', 'CONFIRMED', 'PENDING', 'REJECTED']),
      ('credit_note', 'free_credit_amount_currency', array['ARS', 'USD']),
      ('credit_note', 'offset_amount_currency', array['ARS', 'USD']),
      ('credit_note', 'total_amount_currency', array['ARS', 'USD']),
      ('credit_note_line', 'amount_currency', array['ARS', 'USD']),
      ('credit_note_line', 'free_part_currency', array['ARS', 'USD']),
      ('credit_note_line', 'offset_part_currency', array['ARS', 'USD']),
      ('current_account_entry', 'allocatable_amount_currency', array['ARS', 'USD']),
      ('current_account_entry', 'amount_currency', array['ARS', 'USD']),
      ('current_account_entry', 'currency', array['ARS', 'USD']),
      ('current_account_entry', 'running_balance_amount_currency', array['ARS', 'USD']),
      ('curriculum_plan', 'status', array['ACTIVE', 'DRAFT', 'EXPIRED']),
      ('curriculum_plan_mapping', 'status', array['DRAFT', 'PUBLISHED', 'SUBMITTED', 'SUPERSEDED']),
      ('curriculum_plan_mapping_item', 'kind', array['ADDED', 'EQUIVALENT', 'REMOVED', 'REPLACED', 'SAME']),
      ('curriculum_plan_mapping_item', 'merge_rule', array['ALL', 'ANY']),
      ('director_approval_request', 'status', array['APPROVED', 'REJECTED', 'REQUESTED']),
      ('director_approval_request', 'type', array['LATE_EXAM', 'PREREQUISITE_WAIVER']),
      ('debt_block_exception', 'context', array['FINAL_EXAM', 'SUBJECT_ENROLLMENT']),
      ('debt_block_rule', 'context', array['FINAL_EXAM', 'SUBJECT_ENROLLMENT']),
      ('discount_budget', 'budget_line', array['CAMPAIGNS', 'INDIVIDUAL_OFFERS', 'SCHOLARSHIPS']),
      ('discount_budget', 'currency', array['ARS', 'USD']),
      ('discount_budget_entry', 'currency', array['ARS', 'USD']),
      ('discount_budget_entry', 'type', array['CONSUMPTION', 'RELEASE', 'RESERVATION']),
      ('discount_offer', 'budget_line', array['CAMPAIGNS', 'INDIVIDUAL_OFFERS', 'SCHOLARSHIPS']),
      ('discount_offer', 'category', array['COURSE', 'ENROLLMENT_FEE', 'FULL_PAYMENT', 'RETENTION', 'SCHOLARSHIP_INSTALLMENTS']),
      ('discount_offer', 'currency', array['ARS', 'USD']),
      ('discount_offer', 'status', array['APPROVED', 'AWAITING_AUTHORIZATION', 'CANCELLED', 'EXPIRED', 'GRANTED', 'GRANT_FAILED', 'REJECTED', 'REQUESTED']),
      ('discount_offer', 'terms_currency', array['ARS', 'USD']),
      ('discount_offer_enrollment_reservation', 'currency', array['ARS', 'USD']),
      ('discount_definition_status_change', 'event', array['DEFINITION_CLOSED', 'DEFINITION_CREATED']),
      ('discount_definition_status_change', 'from_status', array['ACTIVE', 'CLOSED']),
      ('discount_definition_status_change', 'to_status', array['ACTIVE', 'CLOSED']),
      ('document_debt_exception', 'document_type', array['APPROVED_SUBJECTS_CERTIFICATE', 'EXAM_CERTIFICATE', 'EXAM_REGISTRATION_CERTIFICATE', 'GRADUATION_CERTIFICATE', 'INTERMEDIATE_TITLE_CERTIFICATE', 'REGULAR_STUDENT_CERTIFICATE']),
      ('document_debt_exception', 'status', array['ACTIVE', 'EXPIRED', 'USED']),
      ('evaluation_scheme', 'aggregation_method', array['LAST_ATTEMPT', 'MAX_SCORE', 'SIMPLE_AVERAGE', 'WEIGHTED_AVERAGE']),
      ('exam_board', 'status', array['CANCELED', 'CLOSED', 'SCHEDULED']),
      ('exam_board_grade_change', 'field', array['WRITTEN', 'ORAL', 'FINAL']),
      ('exam_board_grade_change', 'status', array['APPLIED', 'PENDING_AUTHORIZATION', 'REJECTED']),
      ('exam_board_instructor', 'role', array['MEMBER', 'PRESIDENT']),
      ('exam_board_registration', 'status', array['ABSENT', 'GRADED', 'REGISTERED', 'WITHDRAWN']),
      ('exam_board_registration_skipped_check', 'check_code', array['PREREQUISITES', 'REGISTRATION_WINDOW']),
      ('exam_board_settings', 'default_president_mode', array['NONE', 'SUBJECT_LEAD_INSTRUCTOR']),
      ('exam_registration_certificate', 'recipient_type', array['EMPLOYER', 'HEALTH_INSURANCE', 'OTHER', 'STUDENT_TRANSPORT']),
      ('exam_registration_certificate', 'status', array['EXPIRED', 'REPLACED', 'REVOKED', 'VALID']),
      ('feature_change_log', 'code', array['ANALYTICS', 'BILLING', 'BILLING_NOTIFICATIONS', 'CHAT', 'CRM', 'EXTERNAL_BILLING', 'FISCAL_INVOICING', 'PAYMENT_METHOD_BANK_TRANSFER', 'PAYMENT_METHOD_CASH', 'PAYMENT_METHOD_GATEWAY', 'WEBSITE']),
      ('gateway_checkout', 'currency', array['ARS', 'USD']),
      ('gateway_checkout', 'gateway', array['DLOCAL', 'MANUAL', 'MERCADO_PAGO']),
      ('grade_item', 'type', array['EXAM', 'FINAL', 'TP']),
      ('grade_item_audit', 'grade_item_type', array['EXAM', 'FINAL', 'TP']),
      ('grade_item_audit', 'kind', array['CORRECTION', 'FINAL_REVERT', 'RECOVERY', 'SYSTEM_REVERT']),
      ('grade_item_audit', 'section_kind', array['COURSE', 'PROGRAM']),
      ('grade_rounding_setting', 'coursework_mode', array['HALF_POINT', 'NEAREST_INTEGER', 'NONE', 'UP_TO_INTEGER']),
      ('grade_rounding_setting', 'final_mode', array['HALF_POINT', 'NEAREST_INTEGER', 'NONE', 'UP_TO_INTEGER']),
      ('grading_rule', 'connector', array['AND', 'OR']),
      ('grading_rule', 'result', array['FAILED', 'FREE', 'GOES_TO_FINAL', 'IN_PROGRESS', 'PROMOTES', 'REGULAR', 'REGULAR_NO_PROMOTION', 'REINCORPORATES', 'RETAKES']),
      ('grading_rule_condition', 'instance_kind', array['ABSENCE_TOTAL', 'COURSEWORK', 'EXAM', 'EXAMS_AVERAGE', 'TOTAL_AVERAGE']),
      ('grading_rule_condition', 'operator', array['EQUAL', 'GREATER', 'GREATER_OR_EQUAL', 'LESS', 'LESS_OR_EQUAL']),
      ('grading_rule_final_grade_instance', 'instance_kind', array['ABSENCE_TOTAL', 'COURSEWORK', 'EXAM', 'EXAMS_AVERAGE', 'TOTAL_AVERAGE']),
      ('grading_rule_set', 'family', array['ATTENDANCE', 'GRADES']),
      ('grading_rule_set', 'status', array['ACTIVE', 'DRAFT', 'RETIRED']),
      ('grading_rule_set_version', 'state', array['DRAFT', 'PUBLISHED']),
      ('graduation_certificate_registry_counter', 'kind', array['COURSE', 'PROGRAM']),
      ('graduation_request', 'certificate_review_status', array['DISABLED', 'ENABLED', 'NOT_REQUIRED', 'PENDING_REVIEW']),
      ('graduation_request', 'status', array['ADMIN_VERIFIED', 'APPROVED', 'REJECTED', 'REQUESTED']),
      ('holiday', 'type', array['BRIDGE', 'MUNICIPAL', 'NATIONAL', 'NON_WORKING_DAY', 'OTHER', 'PROVINCIAL']),
      ('holiday', 'scope', array['BILLING', 'BOTH', 'CLASSES']),
      ('identity_contact_change_log', 'change_type', array['DOCUMENT_CHANGED', 'EMAIL_CHANGE_CONFIRMED', 'EMAIL_CHANGE_REQUESTED']),
      ('import_batch', 'status', array['COMMITTED', 'COMMITTING', 'DRAFT', 'FAILED', 'FILES_UPLOADED', 'PARTIAL', 'ROLLED_BACK', 'ROLLING_BACK', 'SEALED', 'VALIDATED', 'VALIDATING', 'VALIDATION_FAILED']),
      ('import_batch_event', 'type', array['COMMITTED', 'CREATED', 'FILE_UPLOADED', 'RETRIED', 'ROLLBACK_BLOCKED', 'ROLLED_BACK', 'SEALED', 'VALIDATED']),
      ('import_created_entity', 'entity_type', array['ATTENDANCES', 'CURRICULUM', 'GRADE_ITEMS', 'GRADUATIONS', 'MIRROR_PAYERS', 'PERSONS', 'PREREQUISITES', 'PROGRAM_ENROLLMENTS', 'PROGRAMS', 'SECTION_ENROLLMENTS', 'SECTIONS', 'SUBJECTS', 'TERMS']),
      ('import_file', 'entity_type', array['ATTENDANCES', 'CURRICULUM', 'GRADE_ITEMS', 'GRADUATIONS', 'MIRROR_PAYERS', 'PERSONS', 'PREREQUISITES', 'PROGRAM_ENROLLMENTS', 'PROGRAMS', 'SECTION_ENROLLMENTS', 'SECTIONS', 'SUBJECTS', 'TERMS']),
      ('import_row', 'entity_type', array['ATTENDANCES', 'CURRICULUM', 'GRADE_ITEMS', 'GRADUATIONS', 'MIRROR_PAYERS', 'PERSONS', 'PREREQUISITES', 'PROGRAM_ENROLLMENTS', 'PROGRAMS', 'SECTION_ENROLLMENTS', 'SECTIONS', 'SUBJECTS', 'TERMS']),
      ('import_row', 'status', array['COMMITTED', 'CONFLICT', 'ERROR', 'FAILED', 'PENDING', 'UNCHANGED', 'VALID']),
      ('institute_setting', 'code', array['BILLING_NOTIFICATIONS', 'PAYMENT_METHOD_BANK_TRANSFER', 'PAYMENT_METHOD_CASH', 'PAYMENT_METHOD_GATEWAY', 'WHATSAPP_API']),
      ('institute_setting_change_log', 'code', array['BILLING_NOTIFICATIONS', 'PAYMENT_METHOD_BANK_TRANSFER', 'PAYMENT_METHOD_CASH', 'PAYMENT_METHOD_GATEWAY', 'WHATSAPP_API']),
      ('institution_branding', 'kind', array['DARK', 'ICON', 'LIGHT']),
      ('broadcast_recipient', 'exclusion_reason', array['MISSING_TEMPLATE_VARIABLE', 'NO_CHANNEL_ADDRESS', 'NO_CONSENT', 'NO_VALID_PHONE', 'NO_VERIFIED_EMAIL', 'OPTED_OUT', 'SUPPRESSED_HARD_BOUNCE']),
      ('service_api_key', 'scope', array['CATALOG_READ', 'INTAKE_WRITE']),
      ('suppressed_email_address', 'reason', array['BLOCKED', 'DELIVERED', 'HARD_BOUNCE', 'IGNORED', 'INVALID_ADDRESS', 'PROVIDER_ERROR', 'SPAM_COMPLAINT']),
      ('invitation_wave', 'status', array['CANCELLED', 'COMPLETED', 'DRAFT', 'PAUSED', 'RUNNING']),
      ('invitation_wave_recipient', 'exclusion_reason', array['ALREADY_ACTIVE', 'IN_OTHER_WAVE', 'NOT_ELIGIBLE', 'NO_EMAIL', 'SHARED_EMAIL', 'WAVE_CANCELLED']),
      ('invitation_wave_recipient', 'last_error_code', array['BULKHEAD_FULL', 'CIRCUIT_OPEN', 'PROVIDER_REJECTED', 'PROVIDER_UNAVAILABLE', 'TOKEN_ISSUE_FAILED', 'UNKNOWN']),
      ('invitation_wave_recipient', 'status', array['ACTIVATED', 'EXCLUDED', 'FAILED', 'PENDING', 'QUEUED', 'SENT']),
      ('invoice', 'credited_amount_currency', array['ARS', 'USD']),
      ('invoice', 'discounts_total_currency', array['ARS', 'USD']),
      ('invoice', 'lines_total_currency', array['ARS', 'USD']),
      ('invoice', 'outstanding_amount_currency', array['ARS', 'USD']),
      ('invoice', 'paid_amount_currency', array['ARS', 'USD']),
      ('invoice', 'total_currency', array['ARS', 'USD']),
      ('invoice_discount', 'base_amount_currency', array['ARS', 'USD']),
      ('invoice_discount', 'discount_amount_currency', array['ARS', 'USD']),
      ('invoice_line', 'amount_currency', array['ARS', 'USD']),
      ('invoice_line', 'credited_amount_currency', array['ARS', 'USD']),
      ('invoice_line', 'currency', array['ARS', 'USD']),
      ('invoice_line', 'discount_amount_currency', array['ARS', 'USD']),
      ('invoice_line', 'free_credited_amount_currency', array['ARS', 'USD']),
      ('legal_acceptance', 'document_type', array['PRIVACY', 'TERMS']),
      ('legal_document_publication', 'document_type', array['PRIVACY', 'TERMS']),
      ('monthly_invoice_simulation_line', 'total_currency', array['ARS', 'USD']),
      ('notification', 'type', array['CLOSURE_AWAITING_APPROVAL', 'SUSPENSION_APPLIED', 'ENROLLMENT_PLAN_TRANSITIONED', 'ANNOUNCEMENT_PUBLISHED', 'ANNOUNCEMENT_UPDATED', 'ATTENDANCE_CHANGE_REQUEST_APPROVED', 'ATTENDANCE_CHANGE_REQUEST_REJECTED', 'ATTENDANCE_JUSTIFICATION_APPROVED', 'ATTENDANCE_JUSTIFICATION_REJECTED', 'ATTENDANCE_JUSTIFICATION_REOPENED', 'AUTHORIZATION_REQUESTED', 'AUTHORIZATION_REQUEST_EXPIRED', 'CERTIFICATE_EXCEPTION_DECIDED', 'CERTIFICATE_EXCEPTION_DIRECT_CREATED', 'CERTIFICATE_EXCEPTION_REQUESTED', 'CERTIFICATE_INVALIDATED', 'CLOSURE_APPROVED', 'CLOSURE_APPROVED_SUMMARY', 'CLOSURE_CONFIRMATION_REMINDER', 'CLOSURE_EXCEPTION_GRANTED', 'CLOSURE_EXCEPTION_GRANTED_TEACHER', 'CLOSURE_REOPENED', 'COLLECTION_REMINDER', 'CONFIGURATION_CHANGE_APPROVED', 'CONFIGURATION_CHANGE_REJECTED', 'CONFIGURATION_VERSION_CANCELLED', 'COURSE_WAITLIST_EXPIRED', 'CREDIT_NOTE_ISSUED', 'DIRECTOR_APPROVAL_REQUEST_APPROVED', 'DIRECTOR_APPROVAL_REQUEST_REJECTED', 'DISCOUNT_QUOTA_EXHAUSTED', 'DRAFT_INVOICES_AWAITING_REVIEW', 'ENROLLMENT_FEE_EXEMPTION_GRANTED', 'ENROLLMENT_FEE_EXEMPTION_REVOKED', 'EXAM_BOARD_AUTO_CLOSED', 'EXAM_BOARD_CANCELED', 'EXAM_BOARD_RESCHEDULED', 'EXAM_CERTIFICATE_ISSUED', 'GATEWAY_PAYMENT_WITH_GATEWAY_OFF', 'GRADES_PUBLISHED', 'GRADES_RETURNED', 'GRADES_SUBMITTED_FOR_AUTHORIZATION', 'GRADE_CORRECTED', 'GRADUATION_CERTIFICATE_ISSUED', 'GRADUATION_CERTIFICATE_REISSUED', 'GRADUATION_CERTIFICATE_REVOKED', 'GRADUATION_REQUEST_APPROVED', 'GRADUATION_REQUEST_CREATED', 'GRADUATION_REQUEST_DEBT_BLOCKED', 'GRADUATION_REQUEST_OUTDATED', 'GRADUATION_REQUEST_PENDING_REVIEW', 'GRADUATION_REQUEST_REJECTED', 'GRADUATION_REQUEST_VERIFIED', 'HOLIDAYS_MISSING_FOR_NEXT_YEAR', 'INCONSISTENT_ACCOUNT_DETECTED', 'INFORMATIVE_SESSION_CANCELLED', 'INFORMATIVE_SESSION_CHANGED', 'LATE_FEE_CORRECTION_AFTER_FISCAL_WINDOW', 'LATE_FEE_ISSUED', 'LATE_FEE_ISSUED_AFTER_FISCAL_WINDOW', 'LATE_PAYMENT_SETTINGS_CREATED', 'MONTHLY_INVOICE_ITEM_RETRIES_EXHAUSTED', 'MONTHLY_INVOICE_RUN_MISSED', 'NIGHTLY_RUN_COMPLETED_WITH_ERRORS', 'NIGHTLY_RUN_FAILED', 'NIGHTLY_RUN_MISSED', 'OFFER_CYCLE_APPROVED', 'OFFER_CYCLE_REJECTED', 'OFFER_CYCLE_SUBMITTED', 'OVERDUE_CONTACT_LIST_UPDATED', 'PAYMENT_CHARGED_BACK', 'PAYMENT_LEFT_AS_ACCOUNT_CREDIT', 'PAYMENT_RECEIPT_APPLIED_TO_OLDER_DEBT', 'PAYMENT_RECEIPT_APPROVED', 'PAYMENT_RECEIPT_REJECTED', 'PAYMENT_RECEIPT_REVIEW_OVERDUE', 'PLAN_CORRECTION_PRECEPTOR', 'PLAN_CORRECTION_STUDENT', 'PLAN_TRANSITION_BATCH_SUGGESTED', 'PRECEPTOR_COVERAGE_EXPIRED', 'PRECEPTOR_WITHDRAWN', 'PRICE_CHANGE_APPROVED', 'PRICE_CHANGE_REJECTED', 'PROGRAM_APPLICATION_APPROVED', 'PROGRAM_APPLICATION_RECEIVED', 'PROGRAM_APPLICATION_REJECTED', 'PROGRAM_ENROLLMENT_STALLED', 'REGULAR_CERTIFICATE_READY', 'REGULAR_CERTIFICATE_REJECTED', 'SECTION_CHANGED', 'SECTION_CHANGED_TEACHER', 'SECTION_EVAL_CONFIG_APPROVED', 'SECTION_EVAL_CONFIG_PROPOSED', 'SECTION_EVAL_CONFIG_REJECTED', 'SECTION_EVAL_CONFIG_REMINDER', 'SECTION_MODIFICATION_APPROVED', 'SECTION_MODIFICATION_REJECTED', 'SECTION_MODIFICATION_REQUESTED', 'STUDENT_REACTIVATED', 'SUBJECT_APPROVAL_REVERTED', 'SUBJECT_EQUIVALENCE_RECORDED', 'SUBJECT_EQUIVALENCE_VOIDED', 'SUBJECT_WITHDRAWN', 'SUBJECT_WITHDRAWN_TEACHER', 'SUSPENSION_LIFTED', 'TERM_CLOSURE_OVERDUE', 'WAITLIST_ENTRY_EXPIRED', 'WAITLIST_EXPIRING_SOON', 'WAITLIST_PAUSED_BY_SCHEDULE_OVERLAP', 'WAITLIST_PROMOTED', 'WAITLIST_REMOVED_BY_STAFF']),
      ('notification_delivery', 'status', array['DEFERRED', 'DELIVERED', 'DISCARDED', 'FAILED', 'QUEUED', 'READ', 'SENT', 'SENT_SIMULATED', 'SUPPRESSED']),
      ('notification_delivery', 'pricing_category', array['MARKETING', 'UTILITY']),
      ('notification_preference', 'channel', array['APP', 'EMAIL']),
      ('notification_preference', 'event', array['ACCOUNT_CREATED', 'EXAM_BOARD_REGISTERED', 'GRADE_POSTED', 'HOLIDAY_CALENDAR_REMINDER', 'INSTITUTIONAL_NOTICE', 'INVOICE_GENERATED', 'PAYMENT_DUE_SOON', 'SUBJECT_ENROLLMENT']),
      ('preceptor_coverage', 'status', array['ACTIVE', 'CANCELLED', 'ENDED_EARLY']),
      ('payment', 'amount_currency', array['ARS', 'USD']),
      ('payment', 'approved_amount_currency', array['ARS', 'USD']),
      ('payment', 'refunded_amount_currency', array['ARS', 'USD']),
      ('payment_checkout_item', 'outstanding_at_selection_currency', array['ARS', 'USD']),
      ('payment_plan_option', 'cadence', array['ANNUAL_UPFRONT', 'MONTHLY']),
      ('enrollment_plan_transition', 'kind', array['BATCH', 'COHORT_REPOINT', 'IMPORT_BACKFILL', 'INDIVIDUAL', 'REVERT']),
      ('enrollment_plan_transition', 'status', array['APPLIED', 'REVERTED']),
      ('enrollment_plan_transition_item', 'approval_source', array['COURSEWORK', 'EQUIVALENCE']),
      ('enrollment_plan_transition_item', 'outcome', array['KEPT_APPROVED', 'KEPT_OUT_OF_PLAN', 'LEGACY_FINAL_ALLOWED', 'NEWLY_REQUIRED', 'NO_LONGER_REQUIRED', 'REGULARITY_CARRIED', 'STILL_REQUIRED', 'TRANSFERRED_APPROVAL']),
      ('payment_promise', 'currency', array['ARS', 'USD']),
      ('person', 'auth_provider', array['GOOGLE', 'LOCAL']),
      ('person', 'status', array['ACTIVE', 'DELETED', 'INACTIVE']),
      ('person_permission_extension', 'effect', array['ADDED', 'REDUCED']),
      ('plan_transition_batch', 'status', array['APPLIED', 'APPLYING', 'APPROVED', 'CANCELLED', 'DRAFT', 'IN_REVIEW', 'PREVIEWED', 'SUBMITTED']),
      ('plan_transition_candidate', 'decision', array['APPLY', 'EXCLUDE', 'PENDING', 'POSTPONE']),
      ('plan_transition_candidate', 'principal_category', array['CON_APROBADAS_ELIMINADAS', 'CON_CURSADA_EN_CURSO', 'CON_FINAL_PENDIENTE_DE_MESA', 'CON_MATERIAS_NUEVAS', 'CON_REEMPLAZOS', 'CON_REGULAR_SIN_FINAL', 'DATOS_FALTANTES', 'EGRESO_EN_TRAMITE', 'FUERA_DE_PLAZO', 'PROTEGIDO_FALTA_FINAL', 'REINGRESO', 'SIN_CAMBIOS']),
      ('plan_transition_candidate', 'recommendation', array['APPLY', 'EXCLUDE', 'POSTPONE']),
      ('plan_transition_candidate', 'result', array['APPLIED', 'FAILED', 'SKIPPED_STALE']),
      ('plan_transition_candidate', 'verdict', array['BLOCKED', 'CANDIDATE', 'EXCLUDED', 'PROTECTED']),
      ('plan_transition_candidate_category', 'category', array['CON_APROBADAS_ELIMINADAS', 'CON_CURSADA_EN_CURSO', 'CON_FINAL_PENDIENTE_DE_MESA', 'CON_MATERIAS_NUEVAS', 'CON_REEMPLAZOS', 'CON_REGULAR_SIN_FINAL', 'DATOS_FALTANTES', 'EGRESO_EN_TRAMITE', 'FUERA_DE_PLAZO', 'PROTEGIDO_FALTA_FINAL', 'REINGRESO', 'SIN_CAMBIOS']),
      ('platform_feature', 'code', array['ANALYTICS', 'BILLING', 'BILLING_NOTIFICATIONS', 'CHAT', 'CRM', 'EXTERNAL_BILLING', 'FISCAL_INVOICING', 'PAYMENT_METHOD_BANK_TRANSFER', 'PAYMENT_METHOD_CASH', 'PAYMENT_METHOD_GATEWAY', 'WEBSITE']),
      ('platform_institute_admin_command', 'status', array['APPLIED', 'PENDING', 'REJECTED']),
      ('platform_institute_admin_command', 'type', array['CREATE', 'DEACTIVATE', 'RESEND_ACCESS']),
      ('platform_institute_branding_command', 'action', array['REMOVE', 'SET']),
      ('platform_institute_branding_command', 'kind', array['DARK', 'ICON', 'LIGHT']),
      ('platform_institute_branding_command', 'status', array['APPLIED', 'PENDING', 'REJECTED']),
      ('platform_institute_feature_change', 'status', array['APPLIED', 'PENDING', 'REJECTED', 'SUPERSEDED']),
      ('price_version_status_change', 'event', array['APPROVE_FOR_FUTURE', 'APPROVE_FOR_TODAY', 'CANCEL', 'EXPIRE', 'PROPOSE', 'PUBLISH_FOR_FUTURE', 'PUBLISH_FOR_TODAY', 'REACH_START', 'REJECT', 'SUPERSEDE', 'WITHDRAW']),
      ('price_version_status_change', 'from_status', array['CANCELLED', 'EFFECTIVE', 'EXPIRED', 'PROPOSED', 'REJECTED', 'SCHEDULED', 'SUPERSEDED', 'WITHDRAWN']),
      ('price_version_status_change', 'to_status', array['CANCELLED', 'EFFECTIVE', 'EXPIRED', 'PROPOSED', 'REJECTED', 'SCHEDULED', 'SUPERSEDED', 'WITHDRAWN']),
      ('program', 'catalog_area', array['BUSINESS_ADMINISTRATION', 'DESIGN', 'HEALTH', 'LANGUAGES_AND_COMMUNICATION', 'SOCIAL_SCIENCES', 'TECHNOLOGY']),
      ('program', 'level', array['BACHELOR', 'DIPLOMA', 'EXTENSION', 'GRADUATE', 'UNDERGRADUATE']),
      ('program', 'status', array['ACTIVE', 'DELETED', 'INACTIVE']),
      ('program', 'teaching_mode', array['HYBRID', 'IN_PERSON', 'ONLINE']),
      ('program_cohort', 'intake', array['FIRST', 'SECOND']),
      ('program_enrollment', 'status', array['COMPLETED', 'ENROLLED', 'PAUSED', 'WITHDRAWN']),
      ('program_subject', 'category', array['ADDITIONAL_MANDATORY', 'ELECTIVE', 'MANDATORY']),
      ('program_subject', 'curricular_term', array['ANNUAL', 'FIRST', 'SECOND']),
      ('program_subject', 'status', array['ACTIVE', 'DELETED', 'INACTIVE']),
      ('program_subject', 'subject_recurrence', array['ANNUAL', 'PROMOTIONAL']),
      ('program_subject_prerequisite', 'exam_requirement_type', array['APPROVED', 'NOT_REQUIRED', 'PASSED_COURSEWORK']),
      ('program_subject_prerequisite', 'promotion_requirement_type', array['APPROVED', 'NOT_REQUIRED', 'PASSED_COURSEWORK']),
      ('program_subject_prerequisite', 'requirement_type', array['APPROVED', 'NOT_REQUIRED', 'PASSED_COURSEWORK']),
      ('program_subject_prerequisite_history', 'relation_kind', array['COREQUISITE', 'PREREQUISITE']),
      ('program_subject_prerequisite_history', 'exam_requirement_type', array['APPROVED', 'NOT_REQUIRED', 'PASSED_COURSEWORK']),
      ('program_subject_prerequisite_history', 'requirement_type', array['APPROVED', 'NOT_REQUIRED', 'PASSED_COURSEWORK']),
      ('program_subject_prerequisite_history', 'action', array['CREATED', 'REMOVED', 'UPDATED']),
      ('refund', 'amount_currency', array['ARS', 'USD']),
      ('regular_certificate_request', 'channel', array['STAFF', 'STUDENT_PORTAL']),
      ('regular_certificate_request', 'kind', array['COURSE', 'PROGRAM']),
      ('regular_certificate_request', 'outcome', array['ALREADY_ISSUED', 'ISSUED', 'NOT_REGULAR', 'PENDING_APPROVAL', 'PENDING_STAFF', 'REJECTED']),
      ('exam_certificate', 'status', array['VALID', 'EXPIRED', 'REVOKED', 'REPLACED']),
      ('exam_certificate', 'origin', array['SELF_SERVICE', 'ISSUED_BY_TEACHER', 'ISSUED_BY_STAFF']),
      ('exam_certificate', 'recipient_type', array['HEALTH_INSURANCE', 'EMPLOYER', 'STUDENT_TRANSPORT', 'OTHER']),
      ('regular_student_certificate', 'issue_channel', array['STAFF', 'STUDENT_PORTAL']),
      ('regular_student_certificate', 'kind', array['COURSE', 'PROGRAM']),
      ('regular_student_certificate', 'standing_basis', array['BILLING_NOT_ENFORCED', 'BILLING_VERIFIED', 'EXCEPTION_APPROVED', 'MANUALLY_CONFIRMED']),
      ('regular_student_certificate', 'status', array['EXPIRED', 'REVOKED', 'VALID']),
      ('section_evaluation_config', 'status', array['APPROVED', 'DRAFT', 'PENDING_APPROVAL', 'REJECTED']),
      ('section_grade_item_publication', 'grade_item_type', array['EXAM', 'FINAL', 'TP']),
      ('section_grade_item_publication', 'section_kind', array['COURSE', 'PROGRAM']),
      ('section_modification_proposal_slot', 'day_of_week', array['FRIDAY', 'MONDAY', 'SATURDAY', 'SUNDAY', 'THURSDAY', 'TUESDAY', 'WEDNESDAY']),
      ('section_schedule_slot', 'day_of_week', array['FRIDAY', 'MONDAY', 'SATURDAY', 'SUNDAY', 'THURSDAY', 'TUESDAY', 'WEDNESDAY']),
      ('student', 'onboarding_status', array['CONFIRMADO', 'PROSPECTO']),
      ('student', 'withdrawal_reason', array['ABANDONO', 'CAMBIO_CARRERA', 'OTRO']),
      ('student_current_account', 'balance_amount_currency', array['ARS', 'USD']),
      ('student_current_account', 'unallocated_credit_amount_currency', array['ARS', 'USD']),
      ('student_discount_status_change', 'event', array['CONSUMPTION_RETURNED', 'DISCOUNT_GRANTED', 'DISCOUNT_REVOKED', 'ENROLLMENT_ENDED', 'LAST_INSTALLMENT_CONSUMED']),
      ('student_discount_status_change', 'from_status', array['ACTIVE', 'ENDED', 'EXHAUSTED', 'REVOKED']),
      ('student_discount_status_change', 'to_status', array['ACTIVE', 'ENDED', 'EXHAUSTED', 'REVOKED']),
      ('student_document', 'type', array['ANALITICO_SECUNDARIO', 'DNI_DORSO', 'DNI_FRENTE']),
      ('student_status_change', 'change_type', array['REACTIVATED', 'WITHDRAWN']),
      ('subject', 'enrollment_debt_mode', array['GENERAL', 'NEVER', 'OWN_CAP']),
      ('subject', 'final_debt_mode', array['GENERAL', 'NEVER', 'OWN_CAP']),
      ('subject', 'grade_mode', array['NUMERIC', 'PASS_FAIL']),
      ('subject', 'status', array['ACTIVE', 'DRAFT', 'INACTIVE', 'PENDING_APPROVAL', 'REJECTED']),
      ('subject_equivalence', 'status', array['ACTIVE', 'VOIDED']),
      ('subject_section', 'status', array['ACTIVE', 'DELETED', 'INACTIVE']),
      ('subject_section_enrollment', 'status', array['APPROVAL_PENDING', 'APPROVED', 'ENROLLED', 'FAILED', 'IN_PROGRESS', 'REGULAR', 'WAITLISTED', 'WAITLIST_EXPIRED', 'WITHDRAWN']),
      ('informative_session', 'modality', array['IN_PERSON', 'ONLINE']),
      ('informative_session', 'status', array['CANCELLED', 'COMPLETED', 'SCHEDULED']),
      ('feedback_submission', 'status', array['EXPIRED', 'PENDING', 'REJECTED', 'SENT']),
      ('platform_feedback', 'status', array['NEW', 'RESOLVED', 'SEEN']),
      ('billing_recipient_profile', 'mode', array['SELF', 'THIRD_PARTY']),
      ('billing_recipient_profile', 'document_type', array['CUIL', 'CUIT', 'DNI']),
      ('billing_recipient_profile', 'vat_condition', array['CONSUMIDOR_FINAL', 'EXENTO', 'MONOTRIBUTISTA', 'NO_ALCANZADO', 'RESPONSABLE_INSCRIPTO']),
      ('intermediate_title_certificate', 'status', array['REVOKED', 'VALID']),
      ('intermediate_title_certificate_request', 'channel', array['STAFF', 'STUDENT']),
      ('intermediate_title_certificate_request', 'status', array['APPROVED', 'PENDING', 'REJECTED']),
      ('news_item', 'status', array['DRAFT', 'PUBLISHED']),
      ('passkey_challenge', 'purpose', array['LOGIN', 'REGISTER']),
      ('person_contact_note', 'context', array['ADMISSION', 'COLLECTION', 'RETENTION']),
      ('person_contact_note', 'type', array['CALL', 'MESSAGE', 'NOTE', 'VISIT']),
      ('person_follow_up_task', 'context', array['ADMISSION', 'COLLECTION', 'RETENTION']),
      ('person_follow_up_task', 'status', array['DONE', 'OPEN']),
      ('prospect_campaign_attribution', 'channel', array['ACADEMIC_OFFER', 'COMMUNICATION', 'PROSPECT_CARD']),
      ('prospect_follow_up', 'loss_reason', array['COST', 'NO_RESPONSE', 'OTHER', 'OTHER_INSTITUTION', 'SCHEDULE']),
      ('prospect_follow_up', 'source', array['INFORMATIVE_SESSION', 'OTHER', 'REFERRAL', 'SOCIAL_MEDIA', 'WALK_IN', 'WEB']),
      ('prospect_follow_up', 'stage', array['APPLICATION_SUBMITTED', 'CONTACTED', 'DOCUMENTATION', 'ENROLLED', 'LOST', 'MEETING', 'NEW']),
      ('subject_section_instructor', 'role', array['ASSISTANT', 'GUEST', 'LAB', 'LEAD', 'PRACTICAL']),
      ('syllabus', 'origin_kind', array['COURSE_SUBJECT', 'SUBJECT']),
      ('syllabus_reference', 'kind', array['BASIC', 'COMPLEMENTARY']),
      ('syllabus_version', 'status', array['DRAFT', 'PUBLISHED']),
      ('term', 'enrollment_override', array['CLOSED', 'OPEN']),
      ('term', 'status', array['ACTIVE', 'DELETED', 'INACTIVE']),
      ('verifiable_document', 'document_type', array['APPROVED_SUBJECTS_CERTIFICATE', 'EXAM_CERTIFICATE', 'EXAM_REGISTRATION_CERTIFICATE', 'GRADUATION_CERTIFICATE', 'INTERMEDIATE_TITLE_CERTIFICATE', 'REGULAR_STUDENT_CERTIFICATE']),
      ('whatsapp_template_mapping', 'status', array['APPROVED', 'PENDING', 'REJECTED']),
      ('whatsapp_template_mapping', 'template_usage', array['ACADEMIC', 'ADMISSION', 'COLLECTIONS', 'INSTITUTIONAL'])
    ) as t(tbl, col, allowed)
  loop
    if to_regclass(spec.tbl) is null or not exists (
      select 1 from information_schema.columns
      where table_schema = current_schema() and table_name = spec.tbl and column_name = spec.col
    ) then
      continue;
    end if;
    for found in execute format(
      'select %I::text as value, count(*) as rows from %I where %I is not null and %I::text <> all ($1) group by 1 order by 1',
      spec.col, spec.tbl, spec.col, spec.col) using spec.allowed
    loop
      raise notice '[V209/V210] %.% valor fuera del enum: % (% filas)', spec.tbl, spec.col, found.value, found.rows;
    end loop;
  end loop;
end $$;
\endif

select :current_version < 214 as run_block \gset
\if :run_block
\echo
\echo [DESTRUCTIVO] [V214] Columnas legado de institution que V214 DESCARTA (si sms_password > 0, rotar esa credencial en el proveedor de SMS: docs/release/institution-sms-credential.md):
select count(*) filter (where facebook is not null) as facebook,
       count(*) filter (where tweeter is not null) as tweeter,
       count(*) filter (where pref_notas is not null) as pref_notas,
       count(*) filter (where pref_calendario is not null) as pref_calendario,
       count(*) filter (where pref_asignar_curso is not null) as pref_asignar_curso,
       count(*) filter (where sms_url is not null) as sms_url,
       count(*) filter (where sms_usuario is not null) as sms_usuario,
       count(*) filter (where sms_password is not null) as sms_password
from institution;
\endif

select :current_version < 215 as run_block \gset
\if :run_block
\echo
\echo [DESTRUCTIVO] [V215] Filas de billing_period que V215 DESCARTA (configuracion sin efecto en la facturacion; solo informativo):
select count(*) as billing_period_rows from billing_period;
\endif

select :current_version < 266 as run_block \gset
\if :run_block
\echo
\echo [V266] Destinatarios de envios COMPLETED o CANCELLED con mas de 12 meses que BroadcastRecipientPurgeJob BORRARA (V266 no aborta; solo informativo). Los envios sin totales congelados no se borran:
select count(*) filter (where b.sent_total is not null) as recipient_rows_to_purge,
       count(*) filter (where b.sent_total is null) as rows_kept_without_frozen_totals
from broadcast_recipient r join broadcast b on b.id = r.broadcast_id
where (b.status = 'CANCELLED' and b.cancelled_at < now() - interval '12 months')
   or (b.status = 'COMPLETED' and b.completed_at < now() - interval '12 months');
\endif

select :current_version < 272 as run_block \gset
\if :run_block
\echo
\echo [V272] Alumnos con mas de una matriculacion activa (ENROLLED, IN_PROGRESS, WAITLISTED) al mismo curso; V272 crea un indice unico parcial y ABORTA si hay filas (resolver antes: retirar o fusionar las duplicadas):
select student_id, course_id, count(*) as active_enrollments, array_agg(id order by id) as enrollment_ids
from course_enrollment
where status in ('ENROLLED', 'IN_PROGRESS', 'WAITLISTED')
group by student_id, course_id
having count(*) > 1;
\endif

select :current_version < 428 as run_block \gset
\if :run_block
\echo
\echo [V428] Solicitudes de pago anual adelantado cuyo payment_id no existe en payment; V428 ABORTA si hay filas (corregir antes: apuntar al pago correcto o dejar payment_id en null; no se borran datos):
select r.id as annual_upfront_request_id, r.payment_id, r.status
from annual_upfront_request r
where r.payment_id is not null
  and not exists (select 1 from payment p where p.id = r.payment_id)
order by r.id;
\endif

select :current_version < 446 as run_block \gset
\if :run_block
\echo
\echo [V446/V451] Egresos importados APROBADOS sin decided_by_id: V446 les reclasifica certificate_review_status (no aborta; V447 valida los CHECK y no puede fallar con estos valores). ENABLED si ya tienen un certificado de egreso VALID o REVOKED; PENDING_REVIEW si no (queda a la espera de que el Director habilite o deshabilite el certificado). Cantidad por estado resultante:
select case when exists (select 1 from graduation_certificate gc
                         where gc.program_enrollment_id = gr.program_enrollment_id and gc.status in ('VALID', 'REVOKED'))
            then 'ENABLED' else 'PENDING_REVIEW' end as certificate_review_status_after_migration,
       count(*) as graduation_requests
from graduation_request gr
where gr.status = 'APPROVED' and gr.decided_by_id is null
group by 1
order by 1;
\endif

select :current_version < 452 as run_block \gset
\if :run_block
\echo
\echo [V452] Codigos de certificados repetidos entre graduation_certificate y regular_student_certificate; V452 ABORTA al poblar verifiable_document (clave primaria por code) si hay filas (corregir antes: regenerar el codigo de uno de los dos):
select c.code, array_agg(c.source order by c.source) as sources, array_agg(c.id order by c.source) as certificate_ids
from (select code, id, 'graduation_certificate' as source from graduation_certificate
      union all
      select code, id, 'regular_student_certificate' from regular_student_certificate) c
group by c.code
having count(*) > 1
order by c.code;
\endif

select :current_version < 463 as run_block \gset
\if :run_block
\echo
\echo [V463] Franjas horarias que V463 recalcula (term_period, occupies, time_span) con un UPDATE que dispara el trigger; V470 vuelve a recalcularlas y crea la proyeccion por docente (no aborta; solo informativo, dimensiona el tiempo del UPDATE):
select count(*) as section_schedule_slots from section_schedule_slot;
\endif

select :current_version < 465 as run_block \gset
\if :run_block
\echo
\echo [V465] Constancias de inscripcion a examen cuyo codigo ya existe en el registro verificable (V465 no aborta pero las OMITE del registro: queda sin verificacion publica). El registro se puebla antes con los codigos de graduation_certificate y regular_student_certificate (V452):
select e.id as exam_registration_certificate_id, e.code, other.source as code_already_used_by
from exam_registration_certificate e
join (select code, 'graduation_certificate' as source from graduation_certificate
      union all
      select code, 'regular_student_certificate' from regular_student_certificate) other on other.code = e.code
order by e.id;
\endif

select :current_version < 474 as run_block \gset
\if :run_block
\echo
\echo [V474] Inscripciones a carrera activas (ENROLLED o PAUSED) duplicadas por alumno y carrera (la migracion ABORTA al crear el unico parcial): 'could not create unique index uk_program_enrollment_student_program_active'
select student_id, program_id, count(*) as active_rows, array_agg(id order by id) as ids
from program_enrollment
where status in ('ENROLLED', 'PAUSED')
group by student_id, program_id
having count(*) > 1
order by student_id, program_id;
\endif

select :current_version < 475 as run_block \gset
\if :run_block
\echo
\echo [V475] Solicitudes de constancia PENDING_STAFF duplicadas por inscripcion (la migracion ABORTA al crear el unico parcial): 'could not create unique index uq_regular_cert_request_pending_per_enrollment'
select kind, coalesce(program_enrollment_id, course_enrollment_id) as enrollment_id,
       count(*) as pending_rows, array_agg(id order by id) as ids
from regular_certificate_request
where outcome = 'PENDING_STAFF'
group by kind, coalesce(program_enrollment_id, course_enrollment_id)
having count(*) > 1
order by 1, 2;
\endif

select :current_version < 476 as run_block \gset
\if :run_block
\echo
\echo [V476] Bajas sin fecha efectiva y carreras COMPLETED sin fecha de finalizacion (la migracion NO aborta: los CHECK quedan NOT VALID y las filas existentes siguen; la validacion posterior ABORTA si quedan filas; la correccion afecta recargos y resumen post-baja y es decision de producto):
select 'program_enrollment WITHDRAWN sin withdrawal_effective_date' as violation, count(*) as violating_rows, min(id) as first_id
from program_enrollment where status = 'WITHDRAWN' and withdrawal_effective_date is null
union all
select 'program_enrollment COMPLETED sin completion_date', count(*), min(id)
from program_enrollment where status = 'COMPLETED' and completion_date is null;
\endif

select :current_version < 478 as run_block \gset
\if :run_block
\echo
\echo [V478] Inscripciones a comision cuyo alumno difiere del de su inscripcion padre (la FK compuesta se crea NOT VALID y no aborta; corregir antes de ejecutar VALIDATE CONSTRAINT fk_subject_section_enrollment_parent_student / fk_course_section_enrollment_parent_student; no se borran datos):
select 'subject_section_enrollment' as tbl, count(*) as violating_rows, min(sse.id) as first_id
from subject_section_enrollment sse join program_enrollment pe on pe.id = sse.program_enrollment_id
where sse.student_id <> pe.student_id
union all
select 'course_section_enrollment', count(*), min(cse.id)
from course_section_enrollment cse join course_enrollment ce on ce.id = cse.course_enrollment_id
where cse.student_id <> ce.student_id;
\endif

select :current_version < 479 as run_block \gset
\if :run_block
\echo
\echo [V479] Bajas de curso registradas (withdrawal_registered_on no nula) sin fecha efectiva (la migracion NO aborta: el CHECK queda NOT VALID; la validacion posterior ABORTA si quedan filas; las bajas de lista de espera por staff no tienen registered_on y no cuentan; la correccion afecta recargos y resumen post-baja y es decision de producto):
select count(*) as violating_rows, min(id) as first_id
from course_enrollment
where status = 'WITHDRAWN' and withdrawal_registered_on is not null and withdrawal_effective_date is null;
\endif

select :current_version < 487 as run_block \gset
\if :run_block
\echo
\echo [V487] Ciclos de oferta no rechazados repetidos para el mismo programa o curso y termino (V487 ABORTA al crear los unicos parciales uk_cycle_program_term_active / uk_cycle_course_term_active si hay filas; corregir antes rechazando o eliminando el ciclo sobrante; no se borran datos):
select 'program' as owner_kind, program_id as owner_id, term_id, count(*) as live_cycles, min(id) as first_id
from academic_offering_cycle
where status <> 'REJECTED' and program_id is not null
group by program_id, term_id
having count(*) > 1
union all
select 'course', course_id, term_id, count(*), min(id)
from academic_offering_cycle
where status <> 'REJECTED' and course_id is not null
group by course_id, term_id
having count(*) > 1;
\endif

\echo [V494] Datos que hacen fallar el VALIDATE de V494 (capacidad <= 0, attempt_number < 1, inscripciones cuyo estudiante no coincide con la inscripcion padre); debe devolver 0 filas:
select 'subject_section' as tabla, id from subject_section where capacity <= 0
union all select 'course_section', id from course_section where capacity <= 0
union all select 'course', id from course where capacity <= 0
union all select 'classroom', id from classroom where capacity <= 0
union all select 'subject_section_enrollment.attempt_number', id from subject_section_enrollment where attempt_number < 1
union all select 'course_section_enrollment.attempt_number', id from course_section_enrollment where attempt_number < 1
union all select 'subject_section_enrollment.parent_student', e.id from subject_section_enrollment e
    join program_enrollment p on p.id = e.program_enrollment_id where p.student_id <> e.student_id
union all select 'course_section_enrollment.parent_student', e.id from course_section_enrollment e
    join course_enrollment c on c.id = e.course_enrollment_id where c.student_id <> e.student_id;

select :current_version < 495 as run_block \gset
\if :run_block
\echo
\echo [V495] Matriculas cuya cohorte es de otra carrera (V495 les copiaria el plan de la cohorte ajena; corregir antes alineando la cohorte o la carrera de la matricula; no se borran datos):
select pe.id as enrollment_id, pe.program_id as enrollment_program_id, pe.program_cohort_id, pc.program_id as cohort_program_id
from program_enrollment pe
join program_cohort pc on pc.id = pe.program_cohort_id
where pc.program_id <> pe.program_id
order by pe.id;
\endif

select :current_version < 495 as run_block \gset
\if :run_block
\echo [V495] Cohortes y matriculas cuya carrera no tiene un plan no-DRAFT (V495 ABORTA al validar program_cohort_plan_required y program_enrollment_plan_required; si V490 todavia no corrio, curriculum_plan no existe y esta consulta falla: ignorar el error, V490 crea el plan v1 ACTIVE de cada carrera):
select 'COHORT' as origin, pc.id as row_id, pc.program_id from program_cohort pc
where not exists (select 1 from curriculum_plan cp where cp.program_id = pc.program_id and cp.status <> 'DRAFT')
union all
select 'ENROLLMENT', pe.id, pe.program_id from program_enrollment pe
where not exists (select 1 from curriculum_plan cp where cp.program_id = pe.program_id and cp.status <> 'DRAFT')
order by 1, 2;
\endif

select :current_version < 508 as run_block \gset
\if :run_block
\echo
\echo [V507/V508] Cierres CLOSED que no cumplen el CHECK nuevo (V508 ABORTA al validar ck_commission_closure_closed_has_report si hay filas; no se borran datos: completar libro, folio y quien cerro antes) y auditorias sin actor (V508 valida ck_commission_closure_audit_actor_required); debe devolver 0 filas:
select 'CLOSURE' as origin, id as row_id from commission_closure
where status = 'CLOSED' and (report_number is null or closed_at is null or book is null or folio is null or closed_by_id is null)
union all
select 'AUDIT', id from commission_closure_audit where actor_person_id is null
order by 1, 2;
\endif

select :current_version < 522 as run_block \gset
\if :run_block
\echo
\echo [PLAN-TOTALES] Carreras cuyos totales (anios, creditos, horas) difieren de los de su plan abierto hoy (la version mas reciente no borrador, ACTIVE o EXPIRED, ya iniciada y no vencida); esperado: 0 filas; no depende de una migracion: correrlo siempre antes de desplegar la version con AdoptStartedCurriculumPlanTotalsJob, aunque el bloque quede omitido por la version de la base; cada fila se revisa con Direccion antes del release (no se corrige sola: el job de adopcion tomara los totales del plan):
select p.id as program_id, p.name, cp.id as plan_id, cp.version_number,
       p.total_years as program_total_years, cp.total_years as plan_total_years,
       p.total_credits_required as program_total_credits, cp.total_credits_required as plan_total_credits,
       p.total_hours_required as program_total_hours, cp.total_hours_required as plan_total_hours
from program p
join curriculum_plan cp on cp.program_id = p.id
where cp.status in ('ACTIVE', 'EXPIRED')
  and cp.valid_from <= current_date
  and (cp.valid_until is null or cp.valid_until >= current_date)
  and cp.version_number = (select max(open_plan.version_number) from curriculum_plan open_plan
                           where open_plan.program_id = p.id and open_plan.status in ('ACTIVE', 'EXPIRED')
                             and open_plan.valid_from <= current_date
                             and (open_plan.valid_until is null or open_plan.valid_until >= current_date))
  and (p.total_years is distinct from cp.total_years
       or coalesce(p.total_credits_required, 0) <> cp.total_credits_required
       or p.total_hours_required is distinct from cp.total_hours_required)
order by p.id;
\endif

select :current_version < 528 as run_block \gset
\if :run_block
\echo
\echo [DESTRUCTIVO] [V528] GUARDAR ESTOS LISTADOS ANTES DEL RELEASE: V528 es IRREVERSIBLE (borra permission_module_mode y todos los modulos pasan a ENFORCE). Diagnostico informativo, no aborta. Hasta V528 un modulo sin fila de modo cuenta como LEGACY.
\echo [V528] 1/5 Modos que V528 descarta (todo lo que no sea ENFORCE):
select role, module, mode from permission_module_mode where mode <> 'ENFORCE' order by module, role;
\echo [V528] 2/5 Ediciones de la grilla hechas con PUT /permissions/grid (auditoria PERMISSION_GRID_CHANGED y PERMISSION_SENSITIVE_CHANGED, sin los cambios de modo), ultima edicion por permiso y rol. urgency = URGENTE si el modulo estaba en LEGACY o SHADOW para ese rol (la edicion no regia y desde V528 pasa a ser vinculante); en permisos sensibles con codigo largo el rol no se registra (role null) y se marca URGENTE si algun rol del modulo no estaba en ENFORCE:
with edits as (
    select a.id as audit_id, a.entity_id as permission_id, a.action, a.occurred_at, a.reason,
           string_to_array(a.after_value, ':') as parts
    from audit_log a
    where a.entity_type = 'PERMISSION'
      and a.action in ('PERMISSION_GRID_CHANGED', 'PERMISSION_SENSITIVE_CHANGED')
      and a.before_value not like 'Cambio de modo%'
), parsed as (
    select e.audit_id, e.permission_id, e.action, e.occurred_at, e.reason,
           case when e.action = 'PERMISSION_GRID_CHANGED' and cardinality(e.parts) = 2 then e.parts[1]
                when e.action = 'PERMISSION_SENSITIVE_CHANGED' and cardinality(e.parts) = 3 then e.parts[2] end as role,
           e.parts[cardinality(e.parts)] as state_after_edit
    from edits e
), latest as (
    select distinct on (permission_id, coalesce(role, '')) *
    from parsed
    order by permission_id, coalesce(role, ''), occurred_at desc, audit_id desc
)
select case when exists (select 1 from permission_module_mode m
                         where m.module = p.module and (l.role is null or m.role = l.role) and m.mode <> 'ENFORCE')
                 or (l.role is not null and not exists (select 1 from permission_module_mode m where m.module = p.module and m.role = l.role))
            then 'URGENTE' else 'ya en ENFORCE' end as urgency,
       p.module, p.code as permission_code, p.sensitive, l.role, l.state_after_edit, l.action, l.occurred_at as last_edit_at, l.reason
from latest l
join permission p on p.id = l.permission_id
order by (case when exists (select 1 from permission_module_mode m
                            where m.module = p.module and (l.role is null or m.role = l.role) and m.mode <> 'ENFORCE')
                    or (l.role is not null and not exists (select 1 from permission_module_mode m where m.module = p.module and m.role = l.role))
               then 0 else 1 end), p.module, p.code, l.role;
\echo [V528] 3/5 Todo lo SENSIBLE (monetario y de certificados) concedido hoy en role_permission por rol y modulo, con el modo vigente (sin fila = LEGACY). Todo esto pasa a ser vinculante con V528:
select p.module, rp.role, coalesce(m.mode, 'LEGACY') as current_mode, count(*) as sensitive_permissions, string_agg(p.code, ', ' order by p.code) as permission_codes
from role_permission rp
join permission p on p.id = rp.permission_id
left join permission_module_mode m on m.role = rp.role and m.module = p.module
where p.sensitive
group by p.module, rp.role, coalesce(m.mode, 'LEGACY')
order by (case when coalesce(m.mode, 'LEGACY') = 'ENFORCE' then 1 else 0 end), p.module, rp.role;
\echo [V528] 4/5 Concesiones vigentes por rol y modulo:
select rp.role, p.module, coalesce(m.mode, 'LEGACY') as current_mode, count(*) as granted_permissions
from role_permission rp
join permission p on p.id = rp.permission_id
left join permission_module_mode m on m.role = rp.role and m.module = p.module
group by rp.role, p.module, coalesce(m.mode, 'LEGACY')
order by p.module, rp.role;
\echo [V528] 5/5 Diferencias de role_permission contra la grilla sembrada (copia de la siembra hasta V527, solo permisos que ya existen en esta base). NO ve: cambios hechos fuera de la API (SQL directo), permisos creados despues de V527, ni filas que una migracion pendiente anterior a V528 todavia tiene que sembrar (pueden salir como REVOCADA_RESPECTO_DE_LA_SIEMBRA sin serlo):
with seeded_grid(role, permission_code) as (
    values
        ('ADMINISTRATIVO', 'academicstructure.assign_section_instructor'),
        ('DIRECTOR', 'academicstructure.assign_section_instructor'),
        ('PRECEPTOR', 'academicstructure.assign_section_instructor'),
        ('ADMINISTRATIVO', 'academicstructure.change_catalog_visibility'),
        ('DIRECTOR', 'academicstructure.change_catalog_visibility'),
        ('ADMINISTRATIVO', 'academicstructure.change_course_status'),
        ('DIRECTOR', 'academicstructure.change_course_status'),
        ('ADMINISTRATIVO', 'academicstructure.change_program_status'),
        ('DIRECTOR', 'academicstructure.change_program_status'),
        ('ADMINISTRATIVO', 'academicstructure.change_section_status'),
        ('DIRECTOR', 'academicstructure.change_section_status'),
        ('PRECEPTOR', 'academicstructure.change_section_status'),
        ('ADMINISTRATIVO', 'academicstructure.change_subject_status'),
        ('DIRECTOR', 'academicstructure.change_subject_status'),
        ('ADMINISTRATIVO', 'academicstructure.change_term_status'),
        ('DIRECTOR', 'academicstructure.change_term_status'),
        ('PRECEPTOR', 'academicstructure.change_term_status'),
        ('ADMINISTRATIVO', 'academicstructure.delete_holiday'),
        ('DIRECTOR', 'academicstructure.delete_holiday'),
        ('ADMINISTRATIVO', 'academicstructure.manage_classrooms'),
        ('DIRECTOR', 'academicstructure.manage_classrooms'),
        ('PRECEPTOR', 'academicstructure.manage_classrooms'),
        ('ADMINISTRATIVO', 'academicstructure.manage_courses'),
        ('DIRECTOR', 'academicstructure.manage_courses'),
        ('ADMINISTRATIVO', 'academicstructure.manage_holidays'),
        ('DIRECTOR', 'academicstructure.manage_holidays'),
        ('ADMINISTRATIVO', 'academicstructure.manage_offering_cycle'),
        ('DIRECTOR', 'academicstructure.manage_offering_cycle'),
        ('PRECEPTOR', 'academicstructure.manage_offering_cycle'),
        ('ADMINISTRATIVO', 'academicstructure.manage_preceptor_assignments'),
        ('DIRECTOR', 'academicstructure.manage_preceptor_assignments'),
        ('ADMINISTRATIVO', 'academicstructure.manage_preceptor_coverage'),
        ('DIRECTOR', 'academicstructure.manage_preceptor_coverage'),
        ('ADMINISTRATIVO', 'academicstructure.manage_program_cohorts'),
        ('DIRECTOR', 'academicstructure.manage_program_cohorts'),
        ('ADMINISTRATIVO', 'academicstructure.manage_programs'),
        ('DIRECTOR', 'academicstructure.manage_programs'),
        ('ADMINISTRATIVO', 'academicstructure.manage_sections'),
        ('DIRECTOR', 'academicstructure.manage_sections'),
        ('PRECEPTOR', 'academicstructure.manage_sections'),
        ('DIRECTOR', 'academicstructure.manage_shift_ranges'),
        ('ADMINISTRATIVO', 'academicstructure.manage_subjects'),
        ('DIRECTOR', 'academicstructure.manage_subjects'),
        ('ADMINISTRATIVO', 'academicstructure.manage_term_enrollment_window'),
        ('DIRECTOR', 'academicstructure.manage_term_enrollment_window'),
        ('PRECEPTOR', 'academicstructure.manage_term_enrollment_window'),
        ('ADMINISTRATIVO', 'academicstructure.manage_terms'),
        ('DIRECTOR', 'academicstructure.manage_terms'),
        ('PRECEPTOR', 'academicstructure.manage_terms'),
        ('ADMINISTRATIVO', 'academicstructure.read_classroom_occupancy'),
        ('DIRECTOR', 'academicstructure.read_classroom_occupancy'),
        ('PRECEPTOR', 'academicstructure.read_classroom_occupancy'),
        ('ADMINISTRATIVO', 'academicstructure.read_instructors'),
        ('DIRECTOR', 'academicstructure.read_instructors'),
        ('PRECEPTOR', 'academicstructure.read_instructors'),
        ('ADMINISTRATIVO', 'academicstructure.read_offering_cycle_conflicts'),
        ('DIRECTOR', 'academicstructure.read_offering_cycle_conflicts'),
        ('PRECEPTOR', 'academicstructure.read_offering_cycle_conflicts'),
        ('DIRECTOR', 'academicstructure.read_pending_section_modifications'),
        ('ADMINISTRATIVO', 'academicstructure.read_staff_assignments'),
        ('DIRECTOR', 'academicstructure.read_staff_assignments'),
        ('DOCENTE', 'academicstructure.read_staff_assignments'),
        ('ADMINISTRATIVO', 'academicstructure.remove_section_instructor'),
        ('DIRECTOR', 'academicstructure.remove_section_instructor'),
        ('PRECEPTOR', 'academicstructure.remove_section_instructor'),
        ('ADMINISTRATIVO', 'academicstructure.request_section_modification'),
        ('DIRECTOR', 'academicstructure.request_section_modification'),
        ('PRECEPTOR', 'academicstructure.request_section_modification'),
        ('DIRECTOR', 'academicstructure.review_offering_cycle'),
        ('DIRECTOR', 'academicstructure.review_section_modification'),
        ('DIRECTOR', 'academicstructure.review_subject'),
        ('ADMINISTRATIVO', 'analytics.read_attendance_risk'),
        ('DIRECTOR', 'analytics.read_attendance_risk'),
        ('PRECEPTOR', 'analytics.read_attendance_risk'),
        ('ADMINISTRATIVO', 'analytics.read_cohort_retention'),
        ('DIRECTOR', 'analytics.read_cohort_retention'),
        ('DIRECTOR', 'analytics.read_combined_risk'),
        ('DIRECTOR', 'announcement.create'),
        ('DOCENTE', 'announcement.create'),
        ('DIRECTOR', 'announcement.delete'),
        ('DOCENTE', 'announcement.delete'),
        ('DIRECTOR', 'announcement.preview_audience'),
        ('DOCENTE', 'announcement.preview_audience'),
        ('DIRECTOR', 'announcement.read'),
        ('DOCENTE', 'announcement.read'),
        ('DIRECTOR', 'announcement.update'),
        ('DOCENTE', 'announcement.update'),
        ('DIRECTOR', 'announcement.view_read_receipts'),
        ('PRECEPTOR', 'announcement.view_read_receipts'),
        ('DIRECTOR', 'announcement.view_recipients'),
        ('DOCENTE', 'announcement.view_recipients'),
        ('PRECEPTOR', 'announcement.view_recipients'),
        ('DIRECTOR', 'attendance.cancel_class_session'),
        ('DOCENTE', 'attendance.cancel_class_session'),
        ('ADMINISTRATIVO', 'attendance.export'),
        ('DIRECTOR', 'attendance.export'),
        ('DOCENTE', 'attendance.export'),
        ('PRECEPTOR', 'attendance.export'),
        ('ADMINISTRATIVO', 'attendance.justify'),
        ('DIRECTOR', 'attendance.justify'),
        ('PRECEPTOR', 'attendance.justify'),
        ('ADMINISTRATIVO', 'attendance.read_all_change_requests'),
        ('DIRECTOR', 'attendance.read_all_change_requests'),
        ('ADMINISTRATIVO', 'attendance.read_change_requests'),
        ('DIRECTOR', 'attendance.read_change_requests'),
        ('PRECEPTOR', 'attendance.read_change_requests'),
        ('ADMINISTRATIVO', 'attendance.read_enrollment'),
        ('DIRECTOR', 'attendance.read_enrollment'),
        ('PRECEPTOR', 'attendance.read_enrollment'),
        ('ADMINISTRATIVO', 'attendance.read_justifications'),
        ('DIRECTOR', 'attendance.read_justifications'),
        ('PRECEPTOR', 'attendance.read_justifications'),
        ('ADMINISTRATIVO', 'attendance.read_section'),
        ('DIRECTOR', 'attendance.read_section'),
        ('DOCENTE', 'attendance.read_section'),
        ('PRECEPTOR', 'attendance.read_section'),
        ('DIRECTOR', 'attendance.record'),
        ('DOCENTE', 'attendance.record'),
        ('DIRECTOR', 'attendance.request_change'),
        ('DOCENTE', 'attendance.request_change'),
        ('ADMINISTRATIVO', 'attendance.review_change_request'),
        ('DIRECTOR', 'attendance.review_change_request'),
        ('PRECEPTOR', 'attendance.review_change_request'),
        ('ADMINISTRATIVO', 'attendance.review_justification'),
        ('DIRECTOR', 'attendance.review_justification'),
        ('PRECEPTOR', 'attendance.review_justification'),
        ('DIRECTOR', 'attendance.submit_justification_proof'),
        ('DOCENTE', 'attendance.submit_justification_proof'),
        ('DIRECTOR', 'audit.read'),
        ('ADMINISTRATIVO', 'billing.allocate_account_credit'),
        ('DIRECTOR', 'billing.allocate_account_credit'),
        ('ADMINISTRATIVO', 'billing.approve_draft_invoices'),
        ('DIRECTOR', 'billing.approve_draft_invoices'),
        ('ADMINISTRATIVO', 'billing.cancel_invoice'),
        ('DIRECTOR', 'billing.cancel_invoice'),
        ('DIRECTOR', 'billing.cancel_price_version'),
        ('ADMINISTRATIVO', 'billing.complete_refund'),
        ('DIRECTOR', 'billing.complete_refund'),
        ('DIRECTOR', 'billing.decide_authorization_request'),
        ('ADMINISTRATIVO', 'billing.discard_draft_invoices'),
        ('DIRECTOR', 'billing.discard_draft_invoices'),
        ('ADMINISTRATIVO', 'billing.fail_refund'),
        ('DIRECTOR', 'billing.fail_refund'),
        ('ADMINISTRATIVO', 'billing.grant_student_discount'),
        ('DIRECTOR', 'billing.grant_student_discount'),
        ('ADMINISTRATIVO', 'billing.issue_credit_note'),
        ('DIRECTOR', 'billing.issue_credit_note'),
        ('DIRECTOR', 'billing.issue_monthly_invoices_manually'),
        ('ADMINISTRATIVO', 'billing.manage_discount_definition'),
        ('DIRECTOR', 'billing.manage_discount_definition'),
        ('DIRECTOR', 'billing.manage_payment_gateway'),
        ('DIRECTOR', 'billing.manage_payment_plan_options'),
        ('DIRECTOR', 'billing.manage_promotion'),
        ('ADMINISTRATIVO', 'billing.manage_reminder_config'),
        ('DIRECTOR', 'billing.manage_reminder_config'),
        ('ADMINISTRATIVO', 'billing.manage_year_billing_cohorts'),
        ('DIRECTOR', 'billing.manage_year_billing_cohorts'),
        ('DIRECTOR', 'billing.manage_year_billing_template'),
        ('DIRECTOR', 'billing.preview_approval_revocation'),
        ('ADMINISTRATIVO', 'billing.preview_cash_payment'),
        ('DIRECTOR', 'billing.preview_cash_payment'),
        ('ADMINISTRATIVO', 'billing.preview_invoice_cancellation'),
        ('DIRECTOR', 'billing.preview_invoice_cancellation'),
        ('ADMINISTRATIVO', 'billing.preview_payment_reversal'),
        ('DIRECTOR', 'billing.preview_payment_reversal'),
        ('ADMINISTRATIVO', 'billing.preview_price_change'),
        ('DIRECTOR', 'billing.preview_price_change'),
        ('ADMINISTRATIVO', 'billing.preview_refund'),
        ('DIRECTOR', 'billing.preview_refund'),
        ('ADMINISTRATIVO', 'billing.preview_reminder_impact'),
        ('DIRECTOR', 'billing.preview_reminder_impact'),
        ('ADMINISTRATIVO', 'billing.preview_student_discount'),
        ('DIRECTOR', 'billing.preview_student_discount'),
        ('ADMINISTRATIVO', 'billing.propose_price_change'),
        ('DIRECTOR', 'billing.propose_price_change'),
        ('DIRECTOR', 'billing.publish_annual_upfront_terms'),
        ('ADMINISTRATIVO', 'billing.read_annual_upfront'),
        ('DIRECTOR', 'billing.read_annual_upfront'),
        ('DIRECTOR', 'billing.read_annual_upfront_terms_versions'),
        ('ADMINISTRATIVO', 'billing.read_authorization_requests'),
        ('DIRECTOR', 'billing.read_authorization_requests'),
        ('ADMINISTRATIVO', 'billing.read_bank_transfer_receipts'),
        ('DIRECTOR', 'billing.read_bank_transfer_receipts'),
        ('ADMINISTRATIVO', 'billing.read_billing_metrics'),
        ('DIRECTOR', 'billing.read_billing_metrics'),
        ('ADMINISTRATIVO', 'billing.read_billing_runs'),
        ('DIRECTOR', 'billing.read_billing_runs'),
        ('DIRECTOR', 'billing.read_debtors'),
        ('ADMINISTRATIVO', 'billing.read_discounts'),
        ('DIRECTOR', 'billing.read_discounts'),
        ('ADMINISTRATIVO', 'billing.read_financial_dashboard'),
        ('DIRECTOR', 'billing.read_financial_dashboard'),
        ('ADMINISTRATIVO', 'billing.read_late_payment_settings'),
        ('DIRECTOR', 'billing.read_late_payment_settings'),
        ('ADMINISTRATIVO', 'billing.read_overdue_contacts'),
        ('DIRECTOR', 'billing.read_overdue_contacts'),
        ('ADMINISTRATIVO', 'billing.read_payment_standing'),
        ('DIRECTOR', 'billing.read_payment_standing'),
        ('PRECEPTOR', 'billing.read_payment_standing'),
        ('ADMINISTRATIVO', 'billing.read_payment_standing_history'),
        ('DIRECTOR', 'billing.read_payment_standing_history'),
        ('ADMINISTRATIVO', 'billing.read_prices'),
        ('DIRECTOR', 'billing.read_prices'),
        ('ADMINISTRATIVO', 'billing.read_reminder_config'),
        ('DIRECTOR', 'billing.read_reminder_config'),
        ('ADMINISTRATIVO', 'billing.read_student_billing'),
        ('DIRECTOR', 'billing.read_student_billing'),
        ('ADMINISTRATIVO', 'billing.read_student_billing_overview'),
        ('DIRECTOR', 'billing.read_student_billing_overview'),
        ('ADMINISTRATIVO', 'billing.read_year_billing_templates'),
        ('DIRECTOR', 'billing.read_year_billing_templates'),
        ('ADMINISTRATIVO', 'billing.register_annual_upfront_cash_payment'),
        ('DIRECTOR', 'billing.register_annual_upfront_cash_payment'),
        ('ADMINISTRATIVO', 'billing.register_cash_payment'),
        ('DIRECTOR', 'billing.register_cash_payment'),
        ('ADMINISTRATIVO', 'billing.register_chargeback'),
        ('DIRECTOR', 'billing.register_chargeback'),
        ('ADMINISTRATIVO', 'billing.request_advance_enrollment_fee'),
        ('DIRECTOR', 'billing.request_advance_enrollment_fee'),
        ('ADMINISTRATIVO', 'billing.request_refund'),
        ('DIRECTOR', 'billing.request_refund'),
        ('ADMINISTRATIVO', 'billing.retry_draft_invoice_items'),
        ('DIRECTOR', 'billing.retry_draft_invoice_items'),
        ('ADMINISTRATIVO', 'billing.reverse_chargeback'),
        ('DIRECTOR', 'billing.reverse_chargeback'),
        ('ADMINISTRATIVO', 'billing.review_bank_transfer_receipt'),
        ('DIRECTOR', 'billing.review_bank_transfer_receipt'),
        ('DIRECTOR', 'billing.revoke_payment_approval'),
        ('ADMINISTRATIVO', 'billing.revoke_student_discount'),
        ('DIRECTOR', 'billing.revoke_student_discount'),
        ('DIRECTOR', 'billing.run_billing'),
        ('ADMINISTRATIVO', 'billing.select_payment_plan'),
        ('DIRECTOR', 'billing.select_payment_plan'),
        ('DIRECTOR', 'billing.set_late_payment_settings'),
        ('ADMINISTRATIVO', 'billing.simulate_monthly_run'),
        ('DIRECTOR', 'billing.simulate_monthly_run'),
        ('ADMINISTRATIVO', 'billing.submit_bank_transfer_receipt'),
        ('DIRECTOR', 'billing.submit_bank_transfer_receipt'),
        ('ADMINISTRATIVO', 'billing.validate_discount_definition'),
        ('DIRECTOR', 'billing.validate_discount_definition'),
        ('ADMINISTRATIVO', 'billing.withdraw_authorization_request'),
        ('DIRECTOR', 'billing.withdraw_authorization_request'),
        ('DIRECTOR', 'certificate.approve'),
        ('DIRECTOR', 'certificate.audit_view'),
        ('DIRECTOR', 'certificate.document_settings_manage'),
        ('ADMINISTRATIVO', 'certificate.document_settings_view'),
        ('DIRECTOR', 'certificate.document_settings_view'),
        ('ADMINISTRATIVO', 'certificate.download'),
        ('DIRECTOR', 'certificate.download'),
        ('ADMINISTRATIVO', 'certificate.exam_candidates_view'),
        ('DIRECTOR', 'certificate.exam_candidates_view'),
        ('DOCENTE', 'certificate.exam_candidates_view'),
        ('ADMINISTRATIVO', 'certificate.exam_download'),
        ('DIRECTOR', 'certificate.exam_download'),
        ('DOCENTE', 'certificate.exam_download'),
        ('ADMINISTRATIVO', 'certificate.exam_issue_batch'),
        ('DIRECTOR', 'certificate.exam_issue_batch'),
        ('DOCENTE', 'certificate.exam_issue_batch'),
        ('DIRECTOR', 'certificate.exceptions_approve'),
        ('DIRECTOR', 'certificate.exceptions_create_direct'),
        ('DIRECTOR', 'certificate.exceptions_reject'),
        ('ADMINISTRATIVO', 'certificate.exceptions_request'),
        ('DIRECTOR', 'certificate.exceptions_request'),
        ('ADMINISTRATIVO', 'certificate.exceptions_view'),
        ('DIRECTOR', 'certificate.exceptions_view'),
        ('ADMINISTRATIVO', 'certificate.exceptions_withdraw'),
        ('DIRECTOR', 'certificate.exceptions_withdraw'),
        ('ADMINISTRATIVO', 'certificate.issue'),
        ('DIRECTOR', 'certificate.issue'),
        ('ADMINISTRATIVO', 'certificate.regular_requests_reject'),
        ('DIRECTOR', 'certificate.regular_requests_reject'),
        ('ADMINISTRATIVO', 'certificate.regular_requests_view'),
        ('DIRECTOR', 'certificate.regular_requests_view'),
        ('DIRECTOR', 'certificate.regular_settings_manage'),
        ('ADMINISTRATIVO', 'certificate.regular_settings_view'),
        ('DIRECTOR', 'certificate.regular_settings_view'),
        ('ADMINISTRATIVO', 'certificate.regular_view'),
        ('DIRECTOR', 'certificate.regular_view'),
        ('DIRECTOR', 'certificate.revoke'),
        ('DIRECTOR', 'certificate.signers_manage'),
        ('ADMINISTRATIVO', 'certificate.signers_view'),
        ('DIRECTOR', 'certificate.signers_view'),
        ('DIRECTOR', 'certificate.templates_manage'),
        ('ADMINISTRATIVO', 'certificate.templates_view'),
        ('DIRECTOR', 'certificate.templates_view'),
        ('DIRECTOR', 'dataimport.commit'),
        ('DIRECTOR', 'dataimport.create'),
        ('DIRECTOR', 'dataimport.download'),
        ('DIRECTOR', 'dataimport.read'),
        ('DIRECTOR', 'dataimport.rollback'),
        ('DIRECTOR', 'dataimport.seal'),
        ('DIRECTOR', 'dataimport.upload'),
        ('DIRECTOR', 'dataimport.validate'),
        ('ADMINISTRATIVO', 'document.debt-exception.issue'),
        ('DIRECTOR', 'document.debt-exception.issue'),
        ('ADMINISTRATIVO', 'enrollment.advance_billing_year'),
        ('DIRECTOR', 'enrollment.advance_billing_year'),
        ('PRECEPTOR', 'enrollment.advance_billing_year'),
        ('ADMINISTRATIVO', 'enrollment.change_subject_section'),
        ('DIRECTOR', 'enrollment.change_subject_section'),
        ('PRECEPTOR', 'enrollment.change_subject_section'),
        ('ADMINISTRATIVO', 'enrollment.create_ad_hoc_invoice'),
        ('DIRECTOR', 'enrollment.create_ad_hoc_invoice'),
        ('ADMINISTRATIVO', 'enrollment.create_course_enrollment'),
        ('DIRECTOR', 'enrollment.create_course_enrollment'),
        ('PRECEPTOR', 'enrollment.create_course_enrollment'),
        ('ADMINISTRATIVO', 'enrollment.create_program_enrollment'),
        ('DIRECTOR', 'enrollment.create_program_enrollment'),
        ('PRECEPTOR', 'enrollment.create_program_enrollment'),
        ('DIRECTOR', 'enrollment.decide_director_approval_request'),
        ('ADMINISTRATIVO', 'enrollment.enroll_in_subject_section'),
        ('DIRECTOR', 'enrollment.enroll_in_subject_section'),
        ('PRECEPTOR', 'enrollment.enroll_in_subject_section'),
        ('ADMINISTRATIVO', 'enrollment.grant_enrollment_fee_exemption'),
        ('DIRECTOR', 'enrollment.grant_enrollment_fee_exemption'),
        ('ADMINISTRATIVO', 'enrollment.manage_prospects'),
        ('DIRECTOR', 'enrollment.manage_prospects'),
        ('PRECEPTOR', 'enrollment.manage_prospects'),
        ('ADMINISTRATIVO', 'enrollment.manage_waitlist'),
        ('DIRECTOR', 'enrollment.manage_waitlist'),
        ('ADMINISTRATIVO', 'enrollment.read_course_enrollments'),
        ('DIRECTOR', 'enrollment.read_course_enrollments'),
        ('PRECEPTOR', 'enrollment.read_course_enrollments'),
        ('DIRECTOR', 'enrollment.read_director_approval_requests'),
        ('ADMINISTRATIVO', 'enrollment.read_enrollment_fee'),
        ('DIRECTOR', 'enrollment.read_enrollment_fee'),
        ('PRECEPTOR', 'enrollment.read_enrollment_fee'),
        ('ADMINISTRATIVO', 'enrollment.read_program_applications'),
        ('DIRECTOR', 'enrollment.read_program_applications'),
        ('PRECEPTOR', 'enrollment.read_program_applications'),
        ('ADMINISTRATIVO', 'enrollment.read_program_enrollments'),
        ('DIRECTOR', 'enrollment.read_program_enrollments'),
        ('PRECEPTOR', 'enrollment.read_program_enrollments'),
        ('ADMINISTRATIVO', 'enrollment.read_prospects'),
        ('DIRECTOR', 'enrollment.read_prospects'),
        ('PRECEPTOR', 'enrollment.read_prospects'),
        ('ADMINISTRATIVO', 'enrollment.read_subject_equivalences'),
        ('DIRECTOR', 'enrollment.read_subject_equivalences'),
        ('PRECEPTOR', 'enrollment.read_subject_equivalences'),
        ('ADMINISTRATIVO', 'enrollment.read_waitlists'),
        ('DIRECTOR', 'enrollment.read_waitlists'),
        ('PRECEPTOR', 'enrollment.read_waitlists'),
        ('ADMINISTRATIVO', 'enrollment.record_subject_equivalence'),
        ('DIRECTOR', 'enrollment.record_subject_equivalence'),
        ('ADMINISTRATIVO', 'enrollment.request_director_approval'),
        ('DIRECTOR', 'enrollment.request_director_approval'),
        ('PRECEPTOR', 'enrollment.request_director_approval'),
        ('ADMINISTRATIVO', 'enrollment.review_program_application'),
        ('DIRECTOR', 'enrollment.review_program_application'),
        ('PRECEPTOR', 'enrollment.review_program_application'),
        ('ADMINISTRATIVO', 'enrollment.revoke_enrollment_fee_exemption'),
        ('DIRECTOR', 'enrollment.revoke_enrollment_fee_exemption'),
        ('ADMINISTRATIVO', 'enrollment.void_subject_equivalence'),
        ('DIRECTOR', 'enrollment.void_subject_equivalence'),
        ('ADMINISTRATIVO', 'enrollment.withdraw_enrollment'),
        ('DIRECTOR', 'enrollment.withdraw_enrollment'),
        ('ADMINISTRATIVO', 'enrollment.withdraw_subject'),
        ('DIRECTOR', 'enrollment.withdraw_subject'),
        ('PRECEPTOR', 'enrollment.withdraw_subject'),
        ('ADMINISTRATIVO', 'evaluation.approve_commission_closure'),
        ('DIRECTOR', 'evaluation.approve_commission_closure'),
        ('ADMINISTRATIVO', 'evaluation.cancel_exam_board'),
        ('DIRECTOR', 'evaluation.cancel_exam_board'),
        ('PRECEPTOR', 'evaluation.cancel_exam_board'),
        ('ADMINISTRATIVO', 'evaluation.close_exam_board'),
        ('DIRECTOR', 'evaluation.close_exam_board'),
        ('PRECEPTOR', 'evaluation.close_exam_board'),
        ('DIRECTOR', 'evaluation.confirm_commission_closure'),
        ('DOCENTE', 'evaluation.confirm_commission_closure'),
        ('DIRECTOR', 'evaluation.correct_published_grade'),
        ('DIRECTOR', 'evaluation.load_grade_item'),
        ('DOCENTE', 'evaluation.load_grade_item'),
        ('DIRECTOR', 'evaluation.manage_closure_exceptions'),
        ('ADMINISTRATIVO', 'evaluation.manage_evaluation_schemes'),
        ('DIRECTOR', 'evaluation.manage_evaluation_schemes'),
        ('ADMINISTRATIVO', 'evaluation.manage_exam_boards'),
        ('DIRECTOR', 'evaluation.manage_exam_boards'),
        ('PRECEPTOR', 'evaluation.manage_exam_boards'),
        ('DIRECTOR', 'evaluation.publish_grades'),
        ('DOCENTE', 'evaluation.publish_grades'),
        ('ADMINISTRATIVO', 'evaluation.read_all_exam_boards'),
        ('DIRECTOR', 'evaluation.read_all_exam_boards'),
        ('PRECEPTOR', 'evaluation.read_all_exam_boards'),
        ('ADMINISTRATIVO', 'evaluation.read_closure_sheets'),
        ('DIRECTOR', 'evaluation.read_closure_sheets'),
        ('DOCENTE', 'evaluation.read_closure_sheets'),
        ('PRECEPTOR', 'evaluation.read_closure_sheets'),
        ('ADMINISTRATIVO', 'evaluation.read_commission_closures'),
        ('DIRECTOR', 'evaluation.read_commission_closures'),
        ('ADMINISTRATIVO', 'evaluation.read_evaluation_settings'),
        ('DIRECTOR', 'evaluation.read_evaluation_settings'),
        ('ADMINISTRATIVO', 'evaluation.read_exam_boards'),
        ('DIRECTOR', 'evaluation.read_exam_boards'),
        ('DOCENTE', 'evaluation.read_exam_boards'),
        ('PRECEPTOR', 'evaluation.read_exam_boards'),
        ('DIRECTOR', 'evaluation.read_grade_grid'),
        ('DOCENTE', 'evaluation.read_grade_grid'),
        ('ADMINISTRATIVO', 'evaluation.read_grade_items'),
        ('DIRECTOR', 'evaluation.read_grade_items'),
        ('PRECEPTOR', 'evaluation.read_grade_items'),
        ('DIRECTOR', 'evaluation.read_grade_oversight'),
        ('DIRECTOR', 'evaluation.record_exam_board_final_grades'),
        ('DOCENTE', 'evaluation.record_exam_board_final_grades'),
        ('DIRECTOR', 'evaluation.record_exam_recovery'),
        ('DOCENTE', 'evaluation.record_exam_recovery'),
        ('DIRECTOR', 'evaluation.reopen_commission_closure'),
        ('DIRECTOR', 'evaluation.reopen_exam_board'),
        ('DIRECTOR', 'evaluation.review_section_evaluation_config'),
        ('DIRECTOR', 'graduation.approve_request'),
        ('ADMINISTRATIVO', 'graduation.read_certificates'),
        ('DIRECTOR', 'graduation.read_certificates'),
        ('ADMINISTRATIVO', 'graduation.read_debt_summary'),
        ('DIRECTOR', 'graduation.read_debt_summary'),
        ('ADMINISTRATIVO', 'graduation.read_requests'),
        ('DIRECTOR', 'graduation.read_requests'),
        ('DIRECTOR', 'graduation.reissue_certificate'),
        ('ADMINISTRATIVO', 'graduation.reject_request'),
        ('DIRECTOR', 'graduation.reject_request'),
        ('DIRECTOR', 'graduation.review_imported_certificate'),
        ('ADMINISTRATIVO', 'graduation.verify_debt'),
        ('DIRECTOR', 'graduation.verify_debt'),
        ('DIRECTOR', 'identity.change_staff_role'),
        ('ADMINISTRATIVO', 'identity.create_staff'),
        ('DIRECTOR', 'identity.create_staff'),
        ('ADMINISTRATIVO', 'identity.reactivate_staff'),
        ('DIRECTOR', 'identity.reactivate_staff'),
        ('ADMINISTRATIVO', 'identity.reactivate_student'),
        ('DIRECTOR', 'identity.reactivate_student'),
        ('ADMINISTRATIVO', 'identity.read_academic_settings'),
        ('DIRECTOR', 'identity.read_academic_settings'),
        ('DOCENTE', 'identity.read_academic_settings'),
        ('PRECEPTOR', 'identity.read_academic_settings'),
        ('ADMINISTRATIVO', 'identity.read_legal_acceptances'),
        ('DIRECTOR', 'identity.read_legal_acceptances'),
        ('ADMINISTRATIVO', 'identity.read_staff'),
        ('DIRECTOR', 'identity.read_staff'),
        ('DIRECTOR', 'identity.read_staff_failed_login_attempts'),
        ('ADMINISTRATIVO', 'identity.read_student_withdrawal_reason'),
        ('DIRECTOR', 'identity.read_student_withdrawal_reason'),
        ('ADMINISTRATIVO', 'identity.read_students'),
        ('DIRECTOR', 'identity.read_students'),
        ('PRECEPTOR', 'identity.read_students'),
        ('ADMINISTRATIVO', 'identity.reset_staff_password'),
        ('DIRECTOR', 'identity.reset_staff_password'),
        ('ADMINISTRATIVO', 'identity.reset_student_password'),
        ('DIRECTOR', 'identity.reset_student_password'),
        ('PRECEPTOR', 'identity.reset_student_password'),
        ('DIRECTOR', 'identity.update_academic_settings'),
        ('ADMINISTRATIVO', 'identity.update_staff'),
        ('DIRECTOR', 'identity.update_staff'),
        ('ADMINISTRATIVO', 'identity.withdraw_staff'),
        ('DIRECTOR', 'identity.withdraw_staff'),
        ('ADMINISTRATIVO', 'identity.withdraw_student'),
        ('DIRECTOR', 'identity.withdraw_student'),
        ('DIRECTOR', 'informative_session.manage'),
        ('PRECEPTOR', 'informative_session.manage'),
        ('ADMINISTRATIVO', 'news.manage'),
        ('DIRECTOR', 'news.manage'),
        ('ADMINISTRATIVO', 'notification.cancel_broadcast'),
        ('DIRECTOR', 'notification.cancel_broadcast'),
        ('ADMINISTRATIVO', 'notification.compose_broadcast'),
        ('DIRECTOR', 'notification.compose_broadcast'),
        ('ADMINISTRATIVO', 'notification.confirm_broadcast'),
        ('DIRECTOR', 'notification.confirm_broadcast'),
        ('ADMINISTRATIVO', 'notification.create_message_template'),
        ('DIRECTOR', 'notification.create_message_template'),
        ('DIRECTOR', 'notification.create_whatsapp_template'),
        ('ADMINISTRATIVO', 'notification.deactivate_message_template'),
        ('DIRECTOR', 'notification.deactivate_message_template'),
        ('ADMINISTRATIVO', 'notification.manage_invitation_waves'),
        ('DIRECTOR', 'notification.manage_invitation_waves'),
        ('ADMINISTRATIVO', 'notification.read_broadcasts'),
        ('DIRECTOR', 'notification.read_broadcasts'),
        ('ADMINISTRATIVO', 'notification.read_collection_reminder_metrics'),
        ('DIRECTOR', 'notification.read_collection_reminder_metrics'),
        ('ADMINISTRATIVO', 'notification.read_invitation_waves'),
        ('DIRECTOR', 'notification.read_invitation_waves'),
        ('ADMINISTRATIVO', 'notification.read_message_templates'),
        ('DIRECTOR', 'notification.read_message_templates'),
        ('ADMINISTRATIVO', 'notification.read_simulated_deliveries'),
        ('DIRECTOR', 'notification.read_simulated_deliveries'),
        ('DIRECTOR', 'notification.read_whatsapp_templates'),
        ('ADMINISTRATIVO', 'notification.send_invitation_wave'),
        ('DIRECTOR', 'notification.send_invitation_wave'),
        ('ADMINISTRATIVO', 'notification.update_message_template'),
        ('DIRECTOR', 'notification.update_message_template'),
        ('DIRECTOR', 'notification.update_whatsapp_template'),
        ('DIRECTOR', 'platform.change_billing_notifications'),
        ('DIRECTOR', 'platform.change_payment_methods'),
        ('DIRECTOR', 'platform.change_whatsapp_settings'),
        ('DIRECTOR', 'platform.read_backup_status'),
        ('ADMINISTRATIVO', 'platform.read_institute_settings'),
        ('DIRECTOR', 'platform.read_institute_settings'),
        ('DIRECTOR', 'platform.read_institute_settings_audit'),
        ('ADMINISTRATIVO', 'platform.read_my_payment_methods'),
        ('DIRECTOR', 'platform.read_my_payment_methods'),
        ('DOCENTE', 'platform.read_my_payment_methods'),
        ('PRECEPTOR', 'platform.read_my_payment_methods'),
        ('DIRECTOR', 'platform.read_whatsapp_settings')
), known_seed as (
    select s.role, s.permission_code from seeded_grid s join permission p on p.code = s.permission_code
), current_grid as (
    select rp.role, p.code as permission_code, p.module, p.sensitive
    from role_permission rp join permission p on p.id = rp.permission_id
    where p.code in (select permission_code from known_seed)
)
select 'REVOCADA_RESPECTO_DE_LA_SIEMBRA' as difference, k.role, p.module, k.permission_code, p.sensitive, coalesce(m.mode, 'LEGACY') as current_mode
from known_seed k
join permission p on p.code = k.permission_code
left join permission_module_mode m on m.role = k.role and m.module = p.module
where not exists (select 1 from current_grid c where c.role = k.role and c.permission_code = k.permission_code)
union all
select 'CONCEDIDA_RESPECTO_DE_LA_SIEMBRA', c.role, c.module, c.permission_code, c.sensitive, coalesce(m.mode, 'LEGACY')
from current_grid c
left join permission_module_mode m on m.role = c.role and m.module = c.module
where not exists (select 1 from known_seed k where k.role = c.role and k.permission_code = c.permission_code)
order by 1, 3, 4, 2;
\endif

select :current_version < 536 as run_block \gset
\if :run_block
\echo
\echo [DESTRUCTIVO] [V536] V536 es IRREVERSIBLE: borra permission_module_mode y permission_discrepancy_counter y los permisos identity.manage_permission_modes e identity.read_permission_discrepancies. Informativo: desde V528 los modos son todos ENFORCE y no se generan discrepancias; si aparece alguna fila abajo, V536 la descarta.
\echo [V536] 1/2 Modos distintos de ENFORCE que V536 descarta:
select role, module, mode from permission_module_mode where mode <> 'ENFORCE' order by module, role;
\echo [V536] 2/2 Contadores de discrepancias que V536 descarta:
select c.role, c.module, p.code as permission_code, c.occurrences, c.last_seen_at
from permission_discrepancy_counter c join permission p on p.id = c.permission_id
order by c.module, c.role, p.code;
\endif

select :current_version < 546 as run_block \gset
\if :run_block
\echo
\echo [DESTRUCTIVO] [V546] V546 es IRREVERSIBLE: borra los permisos certificate.approve y certificate.audit_view y sus concesiones. Ningun endpoint los exige (no tienen efecto); informativo: roles que hoy los tienen concedidos:
select rp.role, p.code as permission_code
from role_permission rp join permission p on p.id = rp.permission_id
where p.code in ('certificate.approve', 'certificate.audit_view')
order by p.code, rp.role;
\endif

select :current_version < 549 as run_block \gset
\if :run_block
\echo
\echo [E18 duplicados, issue 2068] Cuotas mensuales vivas duplicadas para el mismo alumno, carrera y periodo (inscripciones distintas); una migracion con indice unico por alumno las rechazaria (resolver antes: cancelar la cuota repetida con nota de credito; no se borran datos):
select e.student_id, e.program_id, l.period, count(*) as live_lines
from invoice_line l join program_enrollment e on e.id = l.program_enrollment_id
where l.fee_type = 'MONTHLY_INSTALLMENT' and l.charge_key_released_at is null
group by e.student_id, e.program_id, l.period
having count(*) > 1
order by e.student_id, l.period;
\endif

\echo
select :current_version < 549 as run_block \gset
\if :run_block
\echo
\echo [E18 duplicados, issue 2068] Cuotas mensuales vivas duplicadas para el mismo alumno, carrera y periodo (inscripciones distintas); una migracion con indice unico por alumno las rechazaria (resolver antes: cancelar la cuota repetida con nota de credito; no se borran datos):
select e.student_id, e.program_id, l.period, count(*) as live_lines
from invoice_line l join program_enrollment e on e.id = l.program_enrollment_id
where l.fee_type = 'MONTHLY_INSTALLMENT' and l.charge_key_released_at is null
group by e.student_id, e.program_id, l.period
having count(*) > 1
order by e.student_id, l.period;
\endif

select :current_version < 699 as run_block \gset
\if :run_block
\echo
\echo [V699] Presupuesto de descuentos por partida anual (la migracion ABORTA si una partida y un ano reunen topes en monedas distintas): partidas SCHOLARSHIPS (SCHOLARSHIP_INSTALLMENTS), CAMPAIGNS (ENROLLMENT_FEE, COURSE) e INDIVIDUAL_OFFERS (RETENTION, FULL_PAYMENT); los trimestres de un ano se suman en el tope anual.
select case category when 'SCHOLARSHIP_INSTALLMENTS' then 'SCHOLARSHIPS' when 'ENROLLMENT_FEE' then 'CAMPAIGNS' when 'COURSE' then 'CAMPAIGNS' else 'INDIVIDUAL_OFFERS' end as budget_line,
    period_year, count(distinct currency) as currencies, count(*) as budgets_merged, sum(limit_amount) as limit_total
from discount_budget
group by 1, period_year
having count(distinct currency) > 1
order by 1, period_year;
\endif

\echo [V778] academic_offering_cycle suma start_date, end_date, registration_start y registration_end (nulas), las copia del periodo y del curso en las filas de cursos y agrega sus CHECK como NOT VALID. Una ventana de inscripcion invertida en course no se copia. Informativo, cursos que quedan sin ventana:
select id, name from course where registration_end < registration_start;

\echo [V781] academic_offering_cycle suma teaching_mode y capacity (nulas), las copia del curso en las filas de cursos y agrega sus CHECK como NOT VALID. Informativo, cursos con cupo no positivo (violarian el CHECK):
select id, name, capacity from course where capacity <= 0;

\echo [V782] Reemplaza el indice unico de comision de curso por periodo por uno sobre borradores identicos. Informativo, borradores de curso repetidos (V782 ABORTA si hay filas):
select course_id, term_id, count(*) from academic_offering_cycle
where status = 'DRAFT' and course_id is not null
group by course_id, term_id having count(*) > 1;

\echo [V784] course_enrollment y course_enrollment_application suman academic_offering_cycle_id (nula) con FK compuesta a la comision del mismo curso, y completa las filas existentes; a los cursos sin comision utilizable les crea una APPROVED. Informativo, cursos con inscriptos, solicitudes o secciones activas sin comision (se crea una APPROVED en ese periodo):
select cj.course_id, cs.term_id
from course_section cs
join course_subject cj on cj.id = cs.course_subject_id
where cs.academic_offering_cycle_id is null and cs.status = 'ACTIVE' and cj.course_id is not null
  and not exists (select 1 from academic_offering_cycle c
                  where c.course_id = cj.course_id and c.term_id = cs.term_id and c.status = 'APPROVED')
union
select co.id, co.term_id
from course co
where (exists (select 1 from course_enrollment e where e.course_id = co.id)
    or exists (select 1 from course_enrollment_application a where a.course_id = co.id))
  and not exists (select 1 from academic_offering_cycle c
                  where c.course_id = co.id and c.term_id = co.term_id and c.status in ('APPROVED', 'CLOSED'))
order by 1, 2;
\echo [V784] Informativo, cursos con ventana de inscripcion invertida: la comision que se les cree queda sin ventana:
select id as course_id, registration_start, registration_end from course where registration_end < registration_start order by id;
\echo [V784] Informativo, inscripciones con secciones en mas de una comision (se elige: sub-inscripcion no dada de baja, luego periodo del curso, luego la mas reciente):
select se.course_enrollment_id, count(distinct cs.academic_offering_cycle_id) as editions
from course_section_enrollment se
join course_section cs on cs.id = se.course_section_id
where cs.academic_offering_cycle_id is not null
group by se.course_enrollment_id
having count(distinct cs.academic_offering_cycle_id) > 1
order by 1;
\echo [V784] Informativo, secciones de curso no activas sin comision y sin comision APPROVED en su periodo (quedan sin comision):
select cs.id as course_section_id, cj.course_id, cs.term_id, cs.status
from course_section cs
join course_subject cj on cj.id = cs.course_subject_id
where cs.academic_offering_cycle_id is null and cs.status <> 'ACTIVE' and cj.course_id is not null
  and not exists (select 1 from academic_offering_cycle c
                  where c.course_id = cj.course_id and c.term_id = cs.term_id and c.status = 'APPROVED')
order by cs.id;

\echo
\echo [E7-3170] Comisiones de curso con las fechas del periodo lectivo aunque el curso dura menos (informativo; no aborta). La facturacion cuenta las cuotas desde el mes de inicio de la comision: corregir la fecha antes de publicar si no es la real:
select cy.id as edition_id, cy.course_id, to_jsonb(cy) ->> 'start_date' as start_date, to_jsonb(cy) ->> 'end_date' as end_date, c.duration_months
from academic_offering_cycle cy
join course c on c.id = cy.course_id
join term t on t.id = cy.term_id
where (to_jsonb(cy) ->> 'start_date')::date = t.start_date::date and (to_jsonb(cy) ->> 'end_date')::date = t.end_date::date
  and c.duration_months < (extract(year from age(date_trunc('month', t.end_date), date_trunc('month', t.start_date))) * 12
                           + extract(month from age(date_trunc('month', t.end_date), date_trunc('month', t.start_date))) + 1)
order by cy.id;

select :current_version < 788 as run_block \gset
\if :run_block
\echo [V788] Copia las asignaciones de preceptor de nivel curso a las comisiones del curso (no puede fallar: no hay restricciones que las filas existentes incumplan). Las de cursos sin comisiones quedan como estan en course_id; la consulta las lista (solo identificadores).
select assignment.course_id, count(*) as assignments_kept_at_course_level
from preceptor_assignment assignment
where assignment.course_id is not null
  and not exists (select 1 from course_subject subject
                  join course_section section on section.course_subject_id = subject.id
                  where subject.course_id = assignment.course_id)
group by assignment.course_id
order by assignment.course_id;

\endif

select :current_version < 790 as run_block \gset
\if :run_block
\echo [V790] Franjas de aula solapadas con las fechas de cada comision de curso (misma aula, dia y hora, fechas que se pisan, ambas ACTIVE); V790 ABORTA al recrear el EXCLUDE si hay filas (corregir antes las fechas de la comision, o mover una franja; no se borran datos):
with slots as (
    select s.id as slot_id, s.classroom_id, s.day_of_week, s.start_time, s.end_time,
           coalesce((to_jsonb(c)->>'start_date')::timestamp, t.start_date) as starts,
           coalesce((to_jsonb(c)->>'end_date')::date + time '23:59:59', t.end_date) as ends
    from section_schedule_slot s
    left join subject_section ss on ss.id = s.subject_section_id
    left join course_section cs on cs.id = s.course_section_id
    join term t on t.id = coalesce(ss.term_id, cs.term_id)
    left join academic_offering_cycle c on c.id = coalesce(ss.academic_offering_cycle_id, cs.academic_offering_cycle_id)
    where coalesce(ss.status, cs.status) = 'ACTIVE'
), periods as (
    select *, case when starts is not null and ends is not null and ends >= starts
                   then tsrange(starts, ends, '[]') end as period
    from slots
)
select a.classroom_id, a.slot_id, b.slot_id as overlapping_slot_id, a.day_of_week, a.start_time, a.end_time
from periods a
join periods b on a.slot_id < b.slot_id and a.classroom_id = b.classroom_id and a.day_of_week = b.day_of_week
    and floor(extract(epoch from a.start_time)) < floor(extract(epoch from b.end_time))
    and floor(extract(epoch from b.start_time)) < floor(extract(epoch from a.end_time))
    and a.period && b.period
order by a.classroom_id, a.slot_id;

\echo [V790] Franjas de docente solapadas con las fechas de cada comision de curso; V790 ABORTA al recrear el EXCLUDE si hay filas:
with slots as (
    select s.id as slot_id, l.instructor_id, s.day_of_week, s.start_time, s.end_time,
           coalesce((to_jsonb(c)->>'start_date')::timestamp, t.start_date) as starts,
           coalesce((to_jsonb(c)->>'end_date')::date + time '23:59:59', t.end_date) as ends
    from section_schedule_slot s
    left join subject_section ss on ss.id = s.subject_section_id
    left join course_section cs on cs.id = s.course_section_id
    join term t on t.id = coalesce(ss.term_id, cs.term_id)
    left join academic_offering_cycle c on c.id = coalesce(ss.academic_offering_cycle_id, cs.academic_offering_cycle_id)
    join (select program_section_id as subject_section_id, null::bigint as course_section_id, instructor_id from subject_section_instructor
          union all
          select null::bigint, course_section_id, instructor_id from course_section_instructor) l
        on (l.subject_section_id is not null and l.subject_section_id = s.subject_section_id)
        or (l.course_section_id is not null and l.course_section_id = s.course_section_id)
    where coalesce(ss.status, cs.status) = 'ACTIVE'
), periods as (
    select distinct slot_id, instructor_id, day_of_week, start_time, end_time,
           case when starts is not null and ends is not null and ends >= starts
                then tsrange(starts, ends, '[]') end as period
    from slots
)
select a.instructor_id, a.slot_id, b.slot_id as overlapping_slot_id, a.day_of_week, a.start_time, a.end_time
from periods a
join periods b on a.slot_id < b.slot_id and a.instructor_id = b.instructor_id and a.day_of_week = b.day_of_week
    and floor(extract(epoch from a.start_time)) < floor(extract(epoch from b.end_time))
    and floor(extract(epoch from b.start_time)) < floor(extract(epoch from a.end_time))
    and a.period && b.period
order by a.instructor_id, a.slot_id;
\endif

select :current_version < 797 as run_block \gset
\if :run_block
\echo
\echo [V797] Matriculaciones a cursos en lista de espera (V797 solo agrega la columna seat_held_until vacia; no aborta, informativo):
select count(*) as waitlisted_course_enrollments from course_enrollment where status = 'WAITLISTED';
\endif

select :current_version < 792 as run_block \gset
\if :run_block
\echo
\echo [E7-3170-b] Solicitudes de curso pendientes en comisiones ya empezadas (informativo; no aborta). Se emitieron con una sola cuota; los meses anteriores no se cobran solos:
select a.id as application_id, a.course_id, a.academic_offering_cycle_id
from course_enrollment_application a
join academic_offering_cycle cy on cy.id = a.academic_offering_cycle_id
where a.course_enrollment_id is null and a.cancelled_at is null
  and (to_jsonb(cy) ->> 'start_date')::date < date_trunc('month', current_date)
order by a.id;
\endif

select :current_version < 799 as run_block \gset
\if :run_block
\echo
\echo [V799] Inscripciones a curso sin precio de cuota para fijar (no aborta: quedan sin precio pactado y se cobra el vigente):
select enrollment.id as course_enrollment_id
from course_enrollment enrollment
where enrollment.status not in ('WAITLISTED', 'WAITLIST_EXPIRED')
  and not exists (select 1
                  from price
                           join price_version version on version.price_id = price.id
                  where price.course_id = enrollment.course_id
                    and price.fee_type = 'MONTHLY_INSTALLMENT'
                    and version.status in ('SCHEDULED', 'EFFECTIVE', 'SUPERSEDED')
                    and version.effective_from <= current_date)
order by enrollment.id;
\endif

select :current_version < 801 as run_block \gset
\if :run_block
\echo [V801] Solo amplia el CHECK de authorization_request.operation_type con CHANGE_COURSE_EDITION_PRICES: no hay filas previas que puedan hacer fallar la migracion.

\endif

select :current_version < 805 as run_block \gset
\if :run_block
\echo [V805] Solo amplia los CHECK de audit_log con COURSE_REGISTRATION_CLOSED y ACADEMIC_OFFERING_CYCLE: no hay filas previas que puedan hacer fallar la migracion.

\endif

select :current_version < 806 as run_block \gset
\if :run_block
\echo [V806] Solo amplia los CHECK de academic_offering_cycle.status, credit_note.reason y audit_log.action: no hay filas previas que puedan hacer fallar la migracion.

\endif

select :current_version < 807 as run_block \gset
\if :run_block
\echo [V807] Crea tablas nuevas vacias para el contenido web de los cursos: no hay filas previas que puedan hacer fallar la migracion.
\endif

select :current_version < 808 as run_block \gset
\if :run_block
\echo [V808] Solo amplia el CHECK de credit_note.reason: no hay filas previas que puedan hacer fallar la migracion.
\endif

\echo [V470] Franjas de aula solapadas (misma aula, mismo dia y hora, periodos de termino que se pisan, ambas de comisiones ACTIVE); V470 ABORTA al crear el EXCLUDE si hay filas (corregir antes: mover una franja a otra aula u horario o desactivar la comision; no se borran datos):
with active_slots as (
    select s.id, s.classroom_id, s.day_of_week, s.start_time, s.end_time,
           tsrange(t.start_date, t.end_date, '[]') as term_period
    from section_schedule_slot s
    left join subject_section ss on ss.id = s.subject_section_id
    left join course_section cs on cs.id = s.course_section_id
    join term t on t.id = coalesce(ss.term_id, cs.term_id)
    where coalesce(ss.status, cs.status) = 'ACTIVE'
      and t.start_date is not null and t.end_date is not null and t.end_date >= t.start_date
)
select a.id as slot_id, b.id as overlapping_slot_id, a.classroom_id, a.day_of_week, a.start_time, a.end_time
from active_slots a
join active_slots b on a.id < b.id and a.classroom_id = b.classroom_id and a.day_of_week = b.day_of_week
    and floor(extract(epoch from a.start_time)) < floor(extract(epoch from b.end_time))
    and floor(extract(epoch from b.start_time)) < floor(extract(epoch from a.end_time))
    and a.term_period && b.term_period
order by a.classroom_id, a.id;

\echo [V470] Franjas de docente solapadas (mismo docente asignado a dos comisiones ACTIVE con franjas que se pisan); V470 ABORTA al poblar la proyeccion si hay filas:
with instructor_slots as (
    select distinct s.id as slot_id, l.instructor_id, s.day_of_week, s.start_time, s.end_time,
           tsrange(t.start_date, t.end_date, '[]') as term_period
    from section_schedule_slot s
    left join subject_section ss on ss.id = s.subject_section_id
    left join course_section cs on cs.id = s.course_section_id
    join term t on t.id = coalesce(ss.term_id, cs.term_id)
    join (select program_section_id as subject_section_id, null::bigint as course_section_id, instructor_id from subject_section_instructor
          union all
          select null::bigint, course_section_id, instructor_id from course_section_instructor) l
        on (l.subject_section_id is not null and l.subject_section_id = s.subject_section_id)
        or (l.course_section_id is not null and l.course_section_id = s.course_section_id)
    where coalesce(ss.status, cs.status) = 'ACTIVE'
      and t.start_date is not null and t.end_date is not null and t.end_date >= t.start_date
)
select a.instructor_id, a.slot_id, b.slot_id as overlapping_slot_id, a.day_of_week, a.start_time, a.end_time
from instructor_slots a
join instructor_slots b on a.slot_id < b.slot_id and a.instructor_id = b.instructor_id and a.day_of_week = b.day_of_week
    and floor(extract(epoch from a.start_time)) < floor(extract(epoch from b.end_time))
    and floor(extract(epoch from b.start_time)) < floor(extract(epoch from a.end_time))
    and a.term_period && b.term_period
order by a.instructor_id, a.slot_id;

\echo [V600] person.must_change_password nace en false para todas las cuentas existentes (nadie queda forzado a cambiar la contrasena) y se agrega TEMPORARY_CREDENTIALS_ISSUED al CHECK ck_audit_log_action (solo lo amplia): no hay filas que puedan hacer fallar la migracion, no requiere chequeo previo.

\echo [V601] informative_session_registration.attended_at nace nula para todas las inscripciones existentes (nadie figura como asistente): columna nullable nueva, no hay filas que puedan hacer fallar la migracion, no requiere chequeo previo.
\echo [V620/V621] person_passkey_handle, person_passkey y passkey_challenge son tablas nuevas: no hay filas previas que puedan hacer fallar la migracion, no requiere chequeo previo. El CHECK de passkey_challenge.purpose esta en la lista de enums de arriba.

\echo [V622] Solo amplia el CHECK ck_audit_log_action con PASSKEY_REGISTERED, PASSKEY_RENAMED y PASSKEY_REMOVED: no hay filas que puedan hacer fallar la migracion, no requiere chequeo previo.
\echo [V659] Amplia el CHECK ck_audit_log_action con PASSKEYS_REVOKED y agrega el permiso identity.passkeys.revoke con sus dos asignaciones: solo amplia y agrega filas, no hay filas que puedan hacer fallar la migracion, no requiere chequeo previo.
\echo [V625] informative_session_registration.attended_at nace nula para todas las inscripciones existentes (nadie figura como asistente): columna nullable nueva, no hay filas que puedan hacer fallar la migracion, no requiere chequeo previo.

\echo [V626] se agrega PROSPECT_OPENED_FROM_INFORMATIVE_SESSION al CHECK ck_audit_log_action (solo lo amplia): no hay filas que puedan hacer fallar la migracion, no requiere chequeo previo.

\echo [V624] Agrega person_passkey_handle.last_password_login_at (default now, rellenada con created_at), mfa_challenge.password_verified (default false) y amplia el CHECK ck_audit_log_action con PASSKEY_SUSPECT_COUNTER: no hay filas que puedan hacer fallar la migracion, no requiere chequeo previo.

\echo [V688/V689] feedback_submission y feedback_attachment son tablas nuevas: no hay filas previas que puedan hacer fallar la migracion, no requiere chequeo previo. El CHECK de feedback_submission.status esta en la lista de enums de arriba.
\echo [V683] Amplia el CHECK contact_consent_source_check con PROVIDER_EVENT (solo lo amplia): no hay filas que puedan hacer fallar la migracion, no requiere chequeo previo.
\echo [V698] plan_transition_batch, plan_transition_candidate y plan_transition_candidate_category son tablas nuevas y se amplian los CHECK ck_audit_log_action y ck_audit_log_entity_type (solo los amplia): no hay filas previas que puedan hacer fallar la migracion, no requiere chequeo previo. Sus CHECK de enum son de tablas nuevas.

\echo [V697] billing_recipient_profile y billing_recipient_profile_change son tablas nuevas, y solo se amplian los CHECK ck_audit_log_action y ck_audit_log_entity_type con BILLING_RECIPIENT_CHANGED y BILLING_RECIPIENT_PROFILE: no hay filas previas que puedan hacer fallar la migracion, no requiere chequeo previo. Los CHECK de los enums de billing_recipient_profile estan en la lista de enums de arriba.
\echo [V716] curriculum_plan_mapping suma submitted_by_id, submitted_at, returned_by_id, returned_at y returned_notes (nullables), amplia el CHECK de status con SUBMITTED, reemplaza el indice unico de borrador por uno que cuenta tambien SUBMITTED, amplia ck_audit_log_action con PLAN_MAPPING_SUBMITTED y PLAN_MAPPING_RETURNED y agrega el permiso academicstructure.resolution_apply para DIRECTOR: ninguna fila existente puede hacerla fallar, no requiere chequeo previo.
\echo [V738] grading_rule_set.family suma ATTENDANCE, grading_rule.result y las instancias de condicion suman valores de asistencia (solo amplian CHECK), grading_rule_condition suma percent_threshold (nullable) y threshold pasa a nullable con un CHECK que las filas existentes cumplen (todas con nota y sin porcentaje): no requiere chequeo previo. Sus CHECK de enum estan en la lista de enums de arriba.
\echo [V737] subject, course_subject, subject_section y course_section suman grading_rule_set_id (nullable, FK), grading_rule_set_version.valid_from_cycle_id suma FK a term (las versiones existentes la tienen en null) y commission_closure_student suma grading_rule_set_version_id y la regla aplicada (nullables) con un CHECK que las filas existentes cumplen al ser nulas; se amplian los CHECK de audit_log (solo los amplia): no requiere chequeo previo.
\echo [V734] grading_rule_set, grading_rule_set_version, grading_rule, grading_rule_condition y grading_rule_final_grade_instance son tablas nuevas, se amplian los CHECK ck_audit_log_action y ck_audit_log_entity_type (solo los amplia) y se agrega el permiso evaluation.manage_grading_rules para DIRECTOR y SUBDIRECTOR: no hay filas previas que puedan hacer fallar la migracion, no requiere chequeo previo. Sus CHECK de enum estan en la lista de enums de arriba.

\echo [V725] program_subject_prerequisite_history es una tabla nueva: no hay filas previas que puedan hacer fallar la migracion, no requiere chequeo previo. Los CHECK de sus enums estan en la lista de enums de arriba.

\echo [V728] exam_board_instructor suma role (default MEMBER; marca PRESIDENT al docente de menor id de cada mesa con tribunal), un indice unico parcial de un presidente por mesa, exam_board suma book_number y folio_number (nullables), exam_board_audit.actor_person_id pasa a nullable y se amplia ck_exam_board_audit_action (sin entrada en la lista de enums: no es un CHECK _enum): ninguna fila existente puede hacerla fallar, no requiere chequeo previo. El CHECK de role esta en la lista de enums de arriba.
\echo [V729] exam_board_settings y exam_board_registration_skipped_check son tablas nuevas, exam_board_registration suma manual_reason y manual_actor_person_id (nullables, con un CHECK de par que las filas existentes cumplen al ser ambas nulas), se agrega un permiso y se amplia ck_audit_log_action con EXAM_BOARD_SETTINGS_CHANGED: no requiere chequeo previo. Los CHECK de sus enums estan en la lista de enums de arriba.
\echo [V741] program_subject_prerequisite suma exam_requirement_type y promotion_requirement_type (NOT NULL, default APPROVED: reproduce lo que se evaluaba antes al rendir y al promocionar) y amplia los CHECK de requirement_type con NOT_REQUIRED; el historial suma las mismas columnas (backfill APPROVED en las filas PREREQUISITE). Solo amplia CHECK y las filas existentes los cumplen: no requiere chequeo previo.
\echo [V732] exam_board_registration suma written_score y oral_score (nullables, con CHECK de rango 1 a 10 que las filas existentes cumplen al ser nulas) y exam_board_grade_change es una tabla nueva: no requiere chequeo previo. Los CHECK de sus enums estan en la lista de enums de arriba.

\echo [V735] grade_rounding_setting es una tabla nueva, commission_closure suma coursework_rounding (nullable, con CHECK que las filas existentes cumplen al ser nulas), se agrega un permiso y se amplia ck_audit_log_action con GRADE_ROUNDING_CHANGED: no requiere chequeo previo. Los CHECK de sus enums estan en la lista de enums de arriba.
\echo [V736] campaign y campaign_channel son tablas nuevas, y solo se amplian los CHECK ck_audit_log_action y ck_audit_log_entity_type con CAMPAIGN_CREATED, CAMPAIGN_UPDATED, CAMPAIGN_ACTIVATED, CAMPAIGN_ENDED y CAMPAIGN: no hay filas previas que puedan hacer fallar la migracion, no requiere chequeo previo. Sus CHECK de enum estan en la lista de enums de arriba.

\echo [V744] subject suma excluded_from_graduation, excluded_from_average y free_exam_allowed como boolean not null default false: las filas existentes quedan con el comportamiento actual (la materia cuenta para egresar, entra al promedio y no se rinde libre), no requiere chequeo previo.
\echo [V740] prospect_campaign_attribution, campaign_conversion y campaign_enrollment_reservation son tablas nuevas, y solo se amplia el CHECK ck_audit_log_action con CAMPAIGN_PROSPECT_ATTRIBUTED y CAMPAIGN_RESERVATION_REJECTED: no hay filas previas que puedan hacer fallar la migracion, no requiere chequeo previo. Sus CHECK de enum estan en la lista de enums de arriba.

\echo [V745] Crea las tablas syllabus, syllabus_version y sus hijos, agrega subject.syllabus_id y course_subject.syllabus_id (nulas) y amplia los CHECK ck_audit_log_action y ck_audit_log_entity_type (solo los amplia): no hay filas previas que puedan hacer fallar la migracion, no requiere chequeo previo.

\echo ===== fin =====

\echo [V721/V722/V723] feedback_submission.outbox_message_id y feedback_attachment.uploaded_at son columnas nuevas nullables, y platform_feedback y platform_feedback_attachment son tablas nuevas: no hay filas previas que puedan hacer fallar la migracion, no requiere chequeo previo. El CHECK de platform_feedback.status esta en la lista de enums de arriba.
\echo [V757] plan_transition_batch gana columnas de devolucion nulas, se amplia ck_audit_log_action con cinco acciones del pase de plan y se actualiza la descripcion de academicstructure.resolution_apply: no hay filas que puedan hacer fallar la migracion, no requiere chequeo previo.
\echo [V758] enrollment_plan_transition y enrollment_plan_transition_item son tablas nuevas, el backfill IMPORT_BACKFILL solo inserta filas y se amplian los CHECK de audit_log.action y notification.type: no hay filas previas que puedan hacer fallar la migracion, no requiere chequeo previo.
