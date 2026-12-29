alter table attendance add column justification_recorded_by_staff boolean not null default false;
alter table attendance add column justification_previous_absence_type_id bigint
    references absence_type (id) on delete set null;
create index idx_attendance_justification_previous_absence_type on attendance (justification_previous_absence_type_id);

do $$
declare
    type_literals text;
begin
    select string_agg(distinct quote_literal(m[1]), ', ') into type_literals
    from pg_constraint c, regexp_matches(pg_get_constraintdef(c.oid), '''([A-Z_]+)''', 'g') as m
    where c.conname = 'notification_type_enum' and c.conrelid = 'notification'::regclass;
    execute 'alter table notification drop constraint notification_type_enum';
    execute 'alter table notification add constraint notification_type_enum check (type in (' || type_literals
        || ', ''ATTENDANCE_JUSTIFICATION_REOPENED'')) not valid';
end $$;

alter table notification validate constraint notification_type_enum;
