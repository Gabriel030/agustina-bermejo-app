alter table subject add column evaluation_scheme_id bigint;
alter table subject add column period_type varchar(20);
alter table course_subject add column evaluation_scheme_id bigint;
alter table course_subject add column period_type varchar(20);

alter table subject add constraint fk_subject_evaluation_scheme foreign key (evaluation_scheme_id) references evaluation_scheme (id);
alter table course_subject add constraint fk_course_subject_evaluation_scheme foreign key (evaluation_scheme_id) references evaluation_scheme (id);

alter table subject add constraint ck_subject_period_type check (period_type is null or period_type in ('QUARTERLY', 'BIMONTHLY', 'ANNUAL'));
alter table course_subject add constraint ck_course_subject_period_type check (period_type is null or period_type in ('QUARTERLY', 'BIMONTHLY', 'ANNUAL'));

create index ix_subject_evaluation_scheme on subject (evaluation_scheme_id);
create index ix_course_subject_evaluation_scheme on course_subject (evaluation_scheme_id);

update subject s
set evaluation_scheme_id = shared.evaluation_scheme_id
from (
    select subject_id, min(evaluation_scheme_id) as evaluation_scheme_id
    from subject_section
    where evaluation_scheme_id is not null
    group by subject_id
    having count(distinct evaluation_scheme_id) = 1
) shared
where s.id = shared.subject_id;

update course_subject cs
set evaluation_scheme_id = shared.evaluation_scheme_id
from (
    select course_subject_id, min(evaluation_scheme_id) as evaluation_scheme_id
    from course_section
    where evaluation_scheme_id is not null
    group by course_subject_id
    having count(distinct evaluation_scheme_id) = 1
) shared
where cs.id = shared.course_subject_id;
