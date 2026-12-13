do $$
declare
    operation_literals text;
    action_literals text;
begin
    select string_agg(distinct quote_literal(m[1]), ', ') into operation_literals
    from pg_constraint c, regexp_matches(pg_get_constraintdef(c.oid), '''([A-Z_]+)''', 'g') as m
    where c.conname = 'authorization_request_operation_type_enum' and c.conrelid = 'authorization_request'::regclass;
    select string_agg(distinct quote_literal(m[1]), ', ') into action_literals
    from pg_constraint c, regexp_matches(pg_get_constraintdef(c.oid), '''([A-Z_]+)''', 'g') as m
    where c.conname = 'ck_audit_log_action' and c.conrelid = 'audit_log'::regclass;
    execute 'alter table authorization_request drop constraint authorization_request_operation_type_enum';
    execute 'alter table authorization_request add constraint authorization_request_operation_type_enum check (operation_type in (' || operation_literals
        || ', ''CHANGE_ENROLLMENT_BILLING_TEMPLATE'')) not valid';
    execute 'alter table audit_log drop constraint ck_audit_log_action';
    execute 'alter table audit_log add constraint ck_audit_log_action check (action in (' || action_literals
        || ', ''ENROLLMENT_BILLING_TEMPLATE_CHANGED'')) not valid';
end $$;

alter table authorization_request validate constraint authorization_request_operation_type_enum;
alter table audit_log validate constraint ck_audit_log_action;
