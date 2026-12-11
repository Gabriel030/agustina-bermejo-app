alter table program_cohort add column code varchar(20);

with numbered as (
    select c.id,
           coalesce(t.year_number, extract(year from c.cursada_start)::int)::text
               || '-' || case c.intake when 'FIRST' then '1' else '2' end || 'C' as base_code,
           row_number() over (
               partition by c.program_id, coalesce(t.year_number, extract(year from c.cursada_start)::int), c.intake
               order by c.id) as sequence
    from program_cohort c
    left join term t on t.id = c.term_id
)
update program_cohort c
set code = case when n.sequence = 1 then n.base_code else n.base_code || '-' || n.sequence end
from numbered n
where n.id = c.id;

alter table program_cohort alter column code set not null;
alter table program_cohort add constraint uk_program_cohort_program_code unique (program_id, code);
