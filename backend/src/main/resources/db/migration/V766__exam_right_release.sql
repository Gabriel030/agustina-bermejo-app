alter table invoice add column exam_right_release varchar(30);
alter table invoice add constraint ck_invoice_exam_right_release
    check (exam_right_release in ('STUDENT_WITHDRAWAL', 'BOARD_CANCELLED'));

alter table credit_note drop constraint ck_credit_note_reason;
alter table credit_note add constraint ck_credit_note_reason
    check (reason in ('BILLING_ERROR', 'CANCELLATION', 'LATE_FEE_ANNULMENT', 'WITHDRAWAL', 'LATE_FEE_CORRECTION', 'ADVANCE_ENROLLMENT_FEE_EXPIRED', 'WAITLIST_EXPIRED',
                      'EARLY_PAYMENT_DISCOUNT', 'EXAM_BOARD_CANCELLED'));
