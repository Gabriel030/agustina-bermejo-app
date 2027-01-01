create or replace function section_schedule_slot_term_period(p_subject_section_id bigint, p_course_section_id bigint)
returns tsrange
language sql
stable
as $$
    select case when p.starts is not null and p.ends is not null and p.ends >= p.starts
                then tsrange(p.starts, p.ends, '[]') end
    from (
        select coalesce(c.start_date::timestamp, t.start_date) as starts,
               coalesce(c.end_date + time '23:59:59', t.end_date) as ends
        from (select term_id, academic_offering_cycle_id from subject_section where id = p_subject_section_id
              union all
              select term_id, academic_offering_cycle_id from course_section where id = p_course_section_id) s
        join term t on t.id = s.term_id
        left join academic_offering_cycle c on c.id = s.academic_offering_cycle_id
    ) p
$$;

create trigger trg_cycle_dates_slot_occupancy
    after update of start_date, end_date on academic_offering_cycle
    for each row
    when (old.start_date is distinct from new.start_date or old.end_date is distinct from new.end_date)
    execute function refresh_cycle_slot_occupancy();

alter table section_schedule_slot drop constraint ex_schedule_slot_classroom_overlap;
alter table section_schedule_slot_instructor drop constraint ex_schedule_slot_instructor_overlap;

update section_schedule_slot set day_of_week = day_of_week;

alter table section_schedule_slot
    add constraint ex_schedule_slot_classroom_overlap
    exclude using gist (classroom_id with =, time_span with &&, term_period with &&)
    where (active);

alter table section_schedule_slot_instructor
    add constraint ex_schedule_slot_instructor_overlap
    exclude using gist (instructor_id with =, time_span with &&, term_period with &&);
