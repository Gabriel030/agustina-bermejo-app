do $$
declare
    action_literals text;
begin
    select string_agg(distinct quote_literal(m[1]), ', ') into action_literals
    from pg_constraint c, regexp_matches(pg_get_constraintdef(c.oid), '''([A-Z_]+)''', 'g') as m
    where c.conname = 'ck_audit_log_action' and c.conrelid = 'audit_log'::regclass;
    execute 'alter table audit_log drop constraint ck_audit_log_action';
    execute 'alter table audit_log add constraint ck_audit_log_action check (action in (' || action_literals
        || ', ''PASSKEYS_REVOKED'')) not valid';
end $$;

alter table audit_log validate constraint ck_audit_log_action;

insert into permission (code, module, description, fixed_to_director, sensitive) values
    ('identity.passkeys.revoke', 'identity', 'Ver y revocar las huellas de ingreso de otra persona', false, true);

insert into role_permission (role, permission_id)
select grants.role, permission.id
from (values
    ('ADMINISTRATIVO', 'identity.passkeys.revoke'),
    ('DIRECTOR', 'identity.passkeys.revoke')
) as grants (role, code)
join permission on permission.code = grants.code;
