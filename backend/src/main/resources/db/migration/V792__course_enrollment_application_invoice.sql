create table course_enrollment_application_invoice (
    application_id bigint not null references course_enrollment_application (id),
    invoice_id bigint not null references invoice (id),
    primary key (application_id, invoice_id),
    constraint uk_course_enrollment_application_invoice_invoice unique (invoice_id)
);
