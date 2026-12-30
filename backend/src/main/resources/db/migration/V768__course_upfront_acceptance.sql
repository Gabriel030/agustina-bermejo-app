CREATE TABLE course_upfront_acceptance (
    id BIGSERIAL PRIMARY KEY,
    course_enrollment_id BIGINT NOT NULL REFERENCES course_enrollment (id),
    accepted_by_person_id BIGINT NOT NULL REFERENCES person (id),
    terms_version VARCHAR(20) NOT NULL,
    terms_text TEXT NOT NULL,
    accepted_at TIMESTAMP NOT NULL,
    CONSTRAINT uq_course_upfront_acceptance UNIQUE (course_enrollment_id, terms_version)
);

CREATE INDEX idx_course_upfront_acceptance_person ON course_upfront_acceptance (accepted_by_person_id);
