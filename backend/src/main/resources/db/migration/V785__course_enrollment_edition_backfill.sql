create temporary table late_missing_course_edition on commit drop as
select cj.course_id, cs.term_id
from course_section cs
join course_subject cj on cj.id = cs.course_subject_id
where cs.academic_offering_cycle_id is null and cs.status = 'ACTIVE' and cj.course_id is not null
  and not exists (select 1 from academic_offering_cycle c
                  where c.course_id = cj.course_id and c.term_id = cs.term_id and c.status = 'APPROVED')
union
select co.id, co.term_id
from course co
where (exists (select 1 from course_enrollment e where e.course_id = co.id)
    or exists (select 1 from course_enrollment_application a where a.course_id = co.id))
  and not exists (select 1 from academic_offering_cycle c
                  where c.course_id = co.id and c.term_id = co.term_id and c.status in ('APPROVED', 'CLOSED'));

insert into academic_offering_cycle (term_id, course_id, status, created_by, created_at,
        start_date, end_date, registration_start, registration_end, teaching_mode, capacity)
select t.id, co.id, 'APPROVED',
       coalesce((select min(pr.person_id) from person_role pr join role r on r.id = pr.role_id where r.name = 'DIRECTOR'),
                (select min(pr.person_id) from person_role pr join role r on r.id = pr.role_id where r.name = 'ADMINISTRATIVO'),
                (select min(id) from person)),
       now(), t.start_date::date,
       case when t.end_date::date >= t.start_date::date then t.end_date::date end,
       case when co.registration_start is null or co.registration_end is null or co.registration_end >= co.registration_start then co.registration_start end,
       case when co.registration_start is null or co.registration_end is null or co.registration_end >= co.registration_start then co.registration_end end,
       co.teaching_mode, co.capacity
from late_missing_course_edition m
join course co on co.id = m.course_id
join term t on t.id = m.term_id
order by co.id, t.id;

update course_section cs
set academic_offering_cycle_id = (select min(c.id) from academic_offering_cycle c
        where c.course_id = cj.course_id and c.term_id = cs.term_id and c.status = 'APPROVED')
from course_subject cj
where cj.id = cs.course_subject_id and cs.academic_offering_cycle_id is null and cj.course_id is not null;

update course_enrollment e
set academic_offering_cycle_id = coalesce(
    (select c.id
     from course_section_enrollment se
     join course_section cs on cs.id = se.course_section_id
     join academic_offering_cycle c on c.id = cs.academic_offering_cycle_id and c.course_id = e.course_id
     join course co on co.id = e.course_id
     where se.course_enrollment_id = e.id
     order by (se.status = 'WITHDRAWN'), (c.term_id <> co.term_id), se.enrolled_at desc nulls last, c.id
     limit 1),
    (select c.id
     from academic_offering_cycle c
     join course co on co.id = c.course_id
     where c.course_id = e.course_id
     order by (c.term_id <> co.term_id),
              case c.status when 'APPROVED' then 0 when 'CLOSED' then 1 when 'PENDING_APPROVAL' then 2 when 'DRAFT' then 3 else 4 end,
              c.id
     limit 1))
where e.academic_offering_cycle_id is null;

update course_enrollment_application a
set academic_offering_cycle_id = coalesce(
    (select e.academic_offering_cycle_id from course_enrollment e
     where e.id = a.course_enrollment_id and e.course_id = a.course_id),
    (select c.id
     from academic_offering_cycle c
     join course co on co.id = c.course_id
     where c.course_id = a.course_id
     order by (c.term_id <> co.term_id),
              case c.status when 'APPROVED' then 0 when 'CLOSED' then 1 when 'PENDING_APPROVAL' then 2 when 'DRAFT' then 3 else 4 end,
              c.id
     limit 1))
where a.academic_offering_cycle_id is null;

do $$
begin
    if exists (select 1 from course_enrollment where academic_offering_cycle_id is null)
       or exists (select 1 from course_enrollment_application where academic_offering_cycle_id is null) then
        raise exception 'course enrollments left without an edition';
    end if;
end $$;
