alter table discount_definition drop constraint discount_definition_discount_type_check;
alter table discount_definition add constraint discount_definition_discount_type_check
    check (discount_type in ('SCHOLARSHIP', 'COHORT_PROMOTION', 'ANNUAL_UPFRONT', 'PAYMENT_METHOD', 'COHORT_ENTRY', 'INDIVIDUAL'));

alter table discount_definition drop constraint ck_discount_definition_calculation_required;
alter table discount_definition add constraint ck_discount_definition_calculation_required
    check (calculation is not null or discount_type in ('SCHOLARSHIP', 'INDIVIDUAL'));

alter table discount_definition drop constraint ck_discount_definition_scholarship_monthly;
alter table discount_definition add constraint ck_discount_definition_scholarship_monthly
    check (discount_type not in ('SCHOLARSHIP', 'INDIVIDUAL') or applicable_invoice_type = 'MONTHLY_INSTALLMENT');

alter table discount_definition drop constraint ck_discount_definition_scope_by_type;
alter table discount_definition add constraint ck_discount_definition_scope_by_type check (
    discount_type = 'COHORT_PROMOTION'
    or (discount_type in ('ANNUAL_UPFRONT', 'INDIVIDUAL') and num_nonnulls(program_cohort_id, course_id) = 0)
    or num_nonnulls(program_id, program_cohort_id, course_id, enrollment_window_from, enrollment_window_to, quota) = 0);

alter table student_discount drop constraint ck_student_discount_individual_no_definition;
