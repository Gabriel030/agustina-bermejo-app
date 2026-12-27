alter table regular_certificate_request drop constraint regular_certificate_request_outcome_enum;
alter table regular_certificate_request
    add constraint regular_certificate_request_outcome_enum
    check (outcome in ('ALREADY_ISSUED', 'ISSUED', 'NOT_REGULAR', 'PENDING_APPROVAL', 'PENDING_STAFF', 'REJECTED'));

drop index uq_regular_cert_request_pending_per_enrollment;
create unique index uq_regular_cert_request_pending_per_enrollment
    on regular_certificate_request (kind, (coalesce(program_enrollment_id, course_enrollment_id)))
    where outcome in ('PENDING_STAFF', 'PENDING_APPROVAL');
