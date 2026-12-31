drop index if exists uk_cycle_course_term_active;

create unique index uk_cycle_course_identical_draft
    on academic_offering_cycle (course_id, term_id, start_date, end_date, registration_start, registration_end)
    nulls not distinct
    where status = 'DRAFT' and course_id is not null;
