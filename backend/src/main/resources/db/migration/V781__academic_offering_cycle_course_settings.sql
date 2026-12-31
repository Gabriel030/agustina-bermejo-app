alter table academic_offering_cycle
    add column teaching_mode varchar(30),
    add column capacity integer;

update academic_offering_cycle cycle
set teaching_mode = course.teaching_mode,
    capacity = course.capacity
from course
where course.id = cycle.course_id;

alter table academic_offering_cycle
    add constraint academic_offering_cycle_teaching_mode_enum
        check (teaching_mode in ('HYBRID', 'IN_PERSON', 'ONLINE')) not valid,
    add constraint academic_offering_cycle_capacity_positive
        check (capacity is null or capacity > 0) not valid,
    add constraint academic_offering_cycle_course_settings_only
        check (course_id is not null or (teaching_mode is null and capacity is null)) not valid;
