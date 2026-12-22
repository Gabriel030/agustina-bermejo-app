create table feedback_submission (
    id uuid primary key,
    submitted_by_person_id bigint not null,
    active_role varchar(30) not null,
    title varchar(120) not null,
    detail varchar(4000) not null,
    about_screen boolean not null,
    screen_pattern varchar(200),
    screen_name varchar(160),
    client_context jsonb not null,
    recent_errors jsonb not null,
    status varchar(12) not null,
    attempts integer not null default 0,
    next_attempt_at timestamptz not null,
    last_error_code varchar(40),
    created_at timestamptz not null,
    sent_at timestamptz,
    purged_at timestamptz,
    constraint fk_feedback_submission_person foreign key (submitted_by_person_id) references person (id),
    constraint feedback_submission_status_enum check (status in ('PENDING', 'SENT', 'REJECTED', 'EXPIRED')),
    constraint ck_feedback_submission_screen check (
        (about_screen and screen_pattern is not null and screen_name is not null)
        or (not about_screen and screen_pattern is null and screen_name is null)),
    constraint ck_feedback_submission_attempts_not_negative check (attempts >= 0)
);

create index feedback_submission_due on feedback_submission (status, next_attempt_at) where status = 'PENDING';
create index feedback_submission_person on feedback_submission (submitted_by_person_id, created_at desc);
