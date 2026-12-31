alter table academic_offering_cycle add column start_date date;
alter table academic_offering_cycle add column end_date date;
alter table academic_offering_cycle add column registration_start timestamp;
alter table academic_offering_cycle add column registration_end timestamp;

update academic_offering_cycle c
set start_date = t.start_date::date,
    end_date = case when t.end_date::date >= t.start_date::date then t.end_date::date end
from term t
where t.id = c.term_id and c.course_id is not null;

update academic_offering_cycle c
set registration_start = co.registration_start,
    registration_end = co.registration_end
from course co
where co.id = c.course_id
  and (co.registration_start is null or co.registration_end is null or co.registration_end >= co.registration_start);

alter table academic_offering_cycle add constraint ck_cycle_dates_only_for_courses
    check (course_id is not null
        or (start_date is null and end_date is null and registration_start is null and registration_end is null)) not valid;
alter table academic_offering_cycle add constraint ck_cycle_date_order
    check (end_date is null or start_date is null or end_date >= start_date) not valid;
alter table academic_offering_cycle add constraint ck_cycle_registration_order
    check (registration_end is null or registration_start is null or registration_end >= registration_start) not valid;
