insert into role_base_permission (role_id, permission_id)
select role.id, permission.id
from (values
    ('DIRECTOR', 'billing.undo_account_credit_allocation'),
    ('DIRECTOR', 'organization.read_chart'),
    ('DIRECTOR', 'organization.manage_chart'),
    ('DIRECTOR', 'organization.delegate'),
    ('DIRECTOR', 'organization.access_all_areas'),
    ('SUBDIRECTOR', 'organization.access_all_areas'),
    ('ADMINISTRATIVO', 'organization.access_all_areas'),
    ('DIRECTOR', 'academicstructure.resolution_apply'),
    ('DIRECTOR', 'academicstructure.correct_locked_plan')
) as grants (role_name, permission_code)
join role on role.name = grants.role_name
join permission on permission.code = grants.permission_code
on conflict do nothing;

insert into permission (code, module, description, fixed_to_director, sensitive, director_irrevocable) values
    ('identity.manage_roles', 'identity', 'Crear, editar y borrar roles del instituto', true, true, true);

insert into role_permission (role, permission_id)
select 'DIRECTOR', permission.id
from permission
where permission.code = 'identity.manage_roles';

insert into role_base_permission (role_id, permission_id)
select role.id, permission.id
from role, permission
where role.name = 'DIRECTOR'
  and permission.code = 'identity.manage_roles';

do $$
declare
    action_literals text;
    entity_type_literals text;
begin
    select string_agg(distinct quote_literal(m[1]), ', ') into action_literals
    from pg_constraint c, regexp_matches(pg_get_constraintdef(c.oid), '''([A-Z_]+)''', 'g') as m
    where c.conname = 'ck_audit_log_action' and c.conrelid = 'audit_log'::regclass;
    select string_agg(distinct quote_literal(m[1]), ', ') into entity_type_literals
    from pg_constraint c, regexp_matches(pg_get_constraintdef(c.oid), '''([A-Z_]+)''', 'g') as m
    where c.conname = 'ck_audit_log_entity_type' and c.conrelid = 'audit_log'::regclass;
    execute 'alter table audit_log drop constraint ck_audit_log_action';
    execute 'alter table audit_log add constraint ck_audit_log_action check (action in (' || action_literals
        || ', ''ROLE_CREATED'', ''ROLE_UPDATED'', ''ROLE_DELETED'')) not valid';
    execute 'alter table audit_log drop constraint ck_audit_log_entity_type';
    execute 'alter table audit_log add constraint ck_audit_log_entity_type check (entity_type in (' || entity_type_literals
        || ', ''ROLE'')) not valid';
end $$;

alter table audit_log validate constraint ck_audit_log_action;
alter table audit_log validate constraint ck_audit_log_entity_type;
