insert into preceptor_assignment (person_id, course_section_id, created_by, created_at)
select assignment.person_id, section.id, assignment.created_by, assignment.created_at
from preceptor_assignment assignment
join course_subject subject on subject.course_id = assignment.course_id
join course_section section on section.course_subject_id = subject.id
on conflict (person_id, course_section_id) where course_section_id is not null do nothing;

delete from preceptor_assignment assignment
where assignment.course_id is not null
  and exists (
      select 1
      from course_subject subject
      join course_section section on section.course_subject_id = subject.id
      where subject.course_id = assignment.course_id
  );
