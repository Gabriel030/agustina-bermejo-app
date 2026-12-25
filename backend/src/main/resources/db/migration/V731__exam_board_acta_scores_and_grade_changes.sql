alter table exam_board_registration add column written_score numeric(4, 2);
alter table exam_board_registration add column oral_score numeric(4, 2);
alter table exam_board_registration add constraint ck_exam_board_registration_written_score
    check (written_score is null or (written_score >= 1 and written_score <= 10));
alter table exam_board_registration add constraint ck_exam_board_registration_oral_score
    check (oral_score is null or (oral_score >= 1 and oral_score <= 10));

create table exam_board_grade_change (
    id bigserial primary key,
    exam_board_id bigint not null references exam_board (id),
    registration_id bigint not null references exam_board_registration (id),
    field varchar(20) not null,
    previous_score numeric(4, 2),
    new_score numeric(4, 2),
    reason varchar(500),
    status varchar(30) not null,
    actor_person_id bigint not null references person (id),
    instructor_id bigint,
    changed_at timestamp not null,
    resolved_by_person_id bigint references person (id),
    resolved_at timestamp,
    resolution_reason varchar(500),
    constraint exam_board_grade_change_field_enum check (field in ('WRITTEN', 'ORAL', 'FINAL')),
    constraint exam_board_grade_change_status_enum check (status in ('APPLIED', 'PENDING_AUTHORIZATION', 'REJECTED'))
);

create index ix_ebgc_exam_board on exam_board_grade_change (exam_board_id, changed_at, id);
create index ix_ebgc_registration on exam_board_grade_change (registration_id);
create index ix_ebgc_actor on exam_board_grade_change (actor_person_id);
create index ix_ebgc_resolved_by on exam_board_grade_change (resolved_by_person_id) where resolved_by_person_id is not null;
create index ix_ebgc_pending on exam_board_grade_change (exam_board_id) where status = 'PENDING_AUTHORIZATION';
