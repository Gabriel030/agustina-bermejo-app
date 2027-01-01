do $$
declare
    operation_literals text;
begin
    select string_agg(distinct quote_literal(m[1]), ', ') into operation_literals
    from pg_constraint c, regexp_matches(pg_get_constraintdef(c.oid), '''([A-Z_]+)''', 'g') as m
    where c.conname = 'authorization_request_operation_type_enum' and c.conrelid = 'authorization_request'::regclass;
    execute 'alter table authorization_request drop constraint authorization_request_operation_type_enum';
    execute 'alter table authorization_request add constraint authorization_request_operation_type_enum check (operation_type in (' || operation_literals
        || ', ''CHANGE_COURSE_EDITION_PRICES'')) not valid';
end $$;

alter table authorization_request validate constraint authorization_request_operation_type_enum;
