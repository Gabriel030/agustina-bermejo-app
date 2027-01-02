do $$
declare
    reason_literals text;
begin
    select string_agg(distinct quote_literal(m[1]), ', ') into reason_literals
    from pg_constraint c, regexp_matches(pg_get_constraintdef(c.oid), '''([A-Z_]+)''', 'g') as m
    where c.conname = 'ck_credit_note_reason' and c.conrelid = 'credit_note'::regclass;
    execute 'alter table credit_note drop constraint ck_credit_note_reason';
    execute 'alter table credit_note add constraint ck_credit_note_reason check (reason in (' || reason_literals
        || ', ''COURSE_SEAT_RELEASED''))';
end $$;
