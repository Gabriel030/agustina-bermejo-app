alter table program add column total_months integer;
alter table curriculum_plan add column total_months integer;
update program set total_months = total_years * 12 where total_years is not null;
update curriculum_plan set total_months = total_years * 12 where total_years is not null;

alter table program_cohort add column expected_graduation_on date;
alter table program_enrollment add column expected_graduation_on date;

update program_cohort c
set expected_graduation_on = (c.cursada_start + make_interval(months => p.total_months) - interval '1 day')::date
from curriculum_plan p
where p.id = c.plan_id and p.total_months is not null;

update program_enrollment e
set expected_graduation_on = c.expected_graduation_on
from program_cohort c
where c.id = e.program_cohort_id;
