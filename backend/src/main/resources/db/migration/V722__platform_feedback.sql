create table platform_feedback (
    id uuid primary key,
    institute_id bigint not null,
    external_id uuid not null,
    active_role varchar(30) not null,
    reporter_name varchar(120) not null,
    reporter_email varchar(254) not null,
    title varchar(120) not null,
    detail varchar(4000) not null,
    about_screen boolean not null,
    screen_pattern varchar(200),
    screen_name varchar(160),
    client_context jsonb not null,
    recent_errors jsonb not null,
    expected_attachments jsonb not null,
    app_version varchar(40),
    backend_version varchar(40),
    status varchar(10) not null default 'NEW',
    submitted_at timestamptz not null,
    received_at timestamptz not null,
    status_changed_at timestamptz,
    constraint fk_platform_feedback_institute foreign key (institute_id) references platform_institute (id),
    constraint uk_platform_feedback_institute_external unique (institute_id, external_id),
    constraint platform_feedback_status_enum check (status in ('NEW', 'SEEN', 'RESOLVED')),
    constraint ck_platform_feedback_screen check (
        (about_screen and screen_pattern is not null and screen_name is not null)
        or (not about_screen and screen_pattern is null and screen_name is null))
);

create index platform_feedback_inbox on platform_feedback (status, submitted_at desc);
create index platform_feedback_filters on platform_feedback (institute_id, active_role, screen_pattern);
create index platform_feedback_received on platform_feedback (institute_id, received_at);
