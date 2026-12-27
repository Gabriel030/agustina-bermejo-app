create table feedback_attachment (
    id uuid primary key,
    submission_id uuid not null,
    position smallint not null,
    storage_path varchar(255) not null,
    content_type varchar(20) not null,
    size_bytes integer not null,
    sha256 char(64) not null,
    constraint fk_feedback_attachment_submission foreign key (submission_id) references feedback_submission (id) on delete cascade,
    constraint ck_feedback_attachment_position check (position between 1 and 3),
    constraint ck_feedback_attachment_content_type check (content_type in ('image/jpeg', 'image/png')),
    constraint ck_feedback_attachment_size_positive check (size_bytes > 0),
    constraint uk_feedback_attachment_submission_position unique (submission_id, position)
);
