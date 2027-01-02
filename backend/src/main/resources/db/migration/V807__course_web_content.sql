CREATE TABLE course_web_content (
    course_id BIGINT PRIMARY KEY REFERENCES course (id) ON DELETE CASCADE,
    tagline VARCHAR(160),
    slug VARCHAR(80),
    featured BOOLEAN NOT NULL DEFAULT FALSE,
    show_seats BOOLEAN NOT NULL DEFAULT FALSE,
    how_it_is_studied VARCHAR(2000),
    practice_places VARCHAR(500),
    plan_note VARCHAR(500),
    CONSTRAINT uq_course_web_content_slug UNIQUE (slug)
);

CREATE TABLE course_web_faq (
    course_id BIGINT NOT NULL REFERENCES course_web_content (course_id) ON DELETE CASCADE,
    position INTEGER NOT NULL,
    question VARCHAR(200) NOT NULL,
    answer VARCHAR(1000) NOT NULL,
    PRIMARY KEY (course_id, position)
);

CREATE TABLE course_web_section (
    course_id BIGINT NOT NULL REFERENCES course_web_content (course_id) ON DELETE CASCADE,
    position INTEGER NOT NULL,
    section_key VARCHAR(40) NOT NULL CHECK (section_key IN ('HOW_IT_IS_STUDIED', 'STUDY_PLAN', 'CERTIFICATE_AND_OUTCOMES', 'FAQ')),
    visible BOOLEAN NOT NULL,
    PRIMARY KEY (course_id, position)
);
