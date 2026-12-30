alter table configuration_version drop constraint configuration_version_scope_check;
alter table configuration_version add constraint configuration_version_scope_check check (scope in ('YEAR_TERMS', 'COHORT_ENTRY', 'LATE_PAYMENT', 'ISSUANCE',
    'ALLOCATION', 'ANNUAL_UPFRONT', 'COURSE_TERMS', 'IRREGULAR_TERMS', 'COLLECTION_REMINDERS', 'BILLING_DASHBOARD_GOALS', 'PROGRAM_REMINDER_SCHEDULE',
    'COURSE_REMINDER_SCHEDULE', 'EXAM_RIGHT'));

alter table configuration_version drop constraint ck_configuration_version_topic;
alter table configuration_version add constraint ck_configuration_version_topic check (
    (scope in ('YEAR_TERMS', 'ANNUAL_UPFRONT') and program_id is not null and term_id is not null and course_id is null and cohort_id is null)
    or (scope = 'COHORT_ENTRY' and cohort_id is not null and program_id is null and term_id is null and course_id is null)
    or (scope = 'COURSE_TERMS' and course_id is not null and program_id is null and term_id is null and cohort_id is null)
    or (scope in ('LATE_PAYMENT', 'ISSUANCE', 'ALLOCATION', 'IRREGULAR_TERMS', 'COLLECTION_REMINDERS', 'BILLING_DASHBOARD_GOALS', 'EXAM_RIGHT')
        and program_id is null and term_id is null and course_id is null and cohort_id is null)
    or (scope = 'PROGRAM_REMINDER_SCHEDULE' and term_id is null and course_id is null and cohort_id is null)
    or (scope = 'COURSE_REMINDER_SCHEDULE' and program_id is null and term_id is null and cohort_id is null));
