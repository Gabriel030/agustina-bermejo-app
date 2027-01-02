alter table academic_offering_cycle drop constraint academic_offering_cycle_status_enum;
alter table academic_offering_cycle
    add constraint academic_offering_cycle_status_enum check (status in ('APPROVED', 'CLOSED', 'DRAFT', 'PENDING_APPROVAL', 'REJECTED', 'SUSPENDED'));

alter table credit_note drop constraint ck_credit_note_reason;
alter table credit_note add constraint ck_credit_note_reason
    check (reason in ('BILLING_ERROR', 'CANCELLATION', 'LATE_FEE_ANNULMENT', 'WITHDRAWAL', 'LATE_FEE_CORRECTION', 'ADVANCE_ENROLLMENT_FEE_EXPIRED', 'WAITLIST_EXPIRED',
                      'EARLY_PAYMENT_DISCOUNT', 'EXAM_BOARD_CANCELLED', 'COURSE_SUSPENDED'));

do $$
declare
    action_literals text;
begin
    select string_agg(distinct quote_literal(m[1]), ', ') into action_literals
    from pg_constraint c, regexp_matches(pg_get_constraintdef(c.oid), '''([A-Z_]+)''', 'g') as m
    where c.conname = 'ck_audit_log_action' and c.conrelid = 'audit_log'::regclass;
    execute 'alter table audit_log drop constraint ck_audit_log_action';
    execute 'alter table audit_log add constraint ck_audit_log_action check (action in (' || action_literals
        || ', ''COURSE_SUSPENDED'')) not valid';
end $$;

alter table audit_log validate constraint ck_audit_log_action;
