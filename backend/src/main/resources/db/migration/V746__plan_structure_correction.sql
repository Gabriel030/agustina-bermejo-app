create table plan_structure_correction (
    id bigserial primary key,
    plan_id bigint not null,
    actor_person_id bigint not null,
    reason varchar(500) not null,
    correction_type varchar(30) not null,
    hardens boolean not null,
    fingerprint varchar(64) not null,
    change_json text not null,
    can_now_enroll_count integer not null,
    now_failing_count integer not null,
    graduation_broken_count integer not null,
    affected_enrollment_ids text not null,
    created_at timestamp not null,
    constraint fk_plan_structure_correction_plan foreign key (plan_id) references curriculum_plan (id),
    constraint fk_plan_structure_correction_actor foreign key (actor_person_id) references person (id),
    constraint ck_plan_structure_correction_type check (correction_type in ('REMOVE_PREREQUISITE', 'ADD_PREREQUISITE', 'REMOVE_COREQUISITE', 'ADD_COREQUISITE', 'UPDATE_SUBJECT', 'ADD_SUBJECT', 'DEACTIVATE_SUBJECT'))
);

create index idx_plan_structure_correction_plan on plan_structure_correction (plan_id, created_at desc);
create index idx_plan_structure_correction_actor on plan_structure_correction (actor_person_id);
