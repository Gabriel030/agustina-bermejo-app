create table program_subject_prerequisite_history (
    id bigserial primary key,
    plan_id bigint not null references curriculum_plan on delete cascade,
    program_subject_id bigint not null references program_subject on delete cascade,
    prerequisite_program_subject_id bigint not null references program_subject on delete cascade,
    relation_kind varchar(20) not null,
    requirement_type varchar(30),
    action varchar(10) not null,
    target_subject_name varchar(255) not null,
    prerequisite_subject_name varchar(255) not null,
    actor_person_id bigint references person,
    occurred_at timestamp(6) not null,
    constraint program_subject_prerequisite_history_relation_kind_enum check (relation_kind in ('PREREQUISITE', 'COREQUISITE')),
    constraint program_subject_prerequisite_history_requirement_type_enum check (requirement_type in ('APPROVED', 'PASSED_COURSEWORK')),
    constraint program_subject_prerequisite_history_action_enum check (action in ('CREATED', 'REMOVED')),
    constraint program_subject_prerequisite_history_requirement_by_kind check (
        (relation_kind = 'PREREQUISITE' and requirement_type is not null)
        or (relation_kind = 'COREQUISITE' and requirement_type is null))
);

create index ix_prereq_history_plan on program_subject_prerequisite_history (plan_id, occurred_at desc, id desc);
create index ix_prereq_history_target on program_subject_prerequisite_history (program_subject_id);
create index ix_prereq_history_prerequisite on program_subject_prerequisite_history (prerequisite_program_subject_id);
create index ix_prereq_history_actor on program_subject_prerequisite_history (actor_person_id);
