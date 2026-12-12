create table prospect_follow_up (
    student_id bigint primary key,
    stage varchar(30) not null default 'NEW',
    source varchar(30),
    assigned_person_id bigint,
    version bigint not null default 0,
    created_at timestamp(6) not null,
    updated_at timestamp(6) not null,
    constraint fk_prospect_follow_up_student foreign key (student_id) references student (id),
    constraint fk_prospect_follow_up_assigned_person foreign key (assigned_person_id) references person (id),
    constraint prospect_follow_up_stage_enum check (stage in ('NEW', 'CONTACTED', 'MEETING', 'DOCUMENTATION', 'APPLICATION_SUBMITTED', 'ENROLLED', 'LOST')),
    constraint prospect_follow_up_source_enum check (source in ('WEB', 'INFORMATIVE_SESSION', 'SOCIAL_MEDIA', 'REFERRAL', 'WALK_IN', 'OTHER'))
);

create index ix_prospect_follow_up_stage on prospect_follow_up (stage);
create index ix_prospect_follow_up_assigned_person on prospect_follow_up (assigned_person_id) where assigned_person_id is not null;

insert into prospect_follow_up (student_id, stage, created_at, updated_at)
select student.id, 'NEW', coalesce(student.registered_at, now()), coalesce(student.registered_at, now())
from student
where student.onboarding_status = 'PROSPECTO';
