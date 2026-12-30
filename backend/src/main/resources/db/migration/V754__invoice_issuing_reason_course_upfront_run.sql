alter table invoice drop constraint invoice_issuing_reason_check;
alter table invoice add constraint invoice_issuing_reason_check check (issuing_reason in
    ('MONTHLY_RUN', 'CATCH_UP', 'PAYMENT_PLAN_SELECTION', 'REACTIVATION', 'ENROLLMENT_FEE_ON_DEMAND',
     'YEAR_CONFIGURATION_CHANGE', 'ANNUAL_UPFRONT_PAYMENT', 'PROGRAM_ADMISSION', 'COURSE_MONTHLY_RUN',
     'COURSE_ADMISSION', 'AD_HOC_CHARGE', 'LATE_FEE', 'UPFRONT', 'LEGACY', 'ENROLLMENT_FEE_ADVANCE',
     'COURSE_UPFRONT_RUN'));
