alter table person_passkey_handle add column last_password_login_at timestamp(6) not null default now();
update person_passkey_handle set last_password_login_at = created_at;

alter table mfa_challenge add column password_verified boolean not null default false;

do $$
declare
    action_literals text;
begin
    select string_agg(distinct quote_literal(m[1]), ', ') into action_literals
    from pg_constraint c, regexp_matches(pg_get_constraintdef(c.oid), '''([A-Z_]+)''', 'g') as m
    where c.conname = 'ck_audit_log_action' and c.conrelid = 'audit_log'::regclass;
    execute 'alter table audit_log drop constraint ck_audit_log_action';
    execute 'alter table audit_log add constraint ck_audit_log_action check (action in (' || action_literals
        || ', ''PASSKEY_SUSPECT_COUNTER'')) not valid';
end $$;

alter table audit_log validate constraint ck_audit_log_action;
