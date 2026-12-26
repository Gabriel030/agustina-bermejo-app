insert into permission (code, module, description, fixed_to_director, sensitive) values
    ('reports.read_student_roster', 'reports', 'Ver la nómina de alumnos de un plan', false, false),
    ('reports.read_regular_not_attending', 'reports', 'Ver los alumnos regulares que no están cursando materias', false, false);

insert into role_permission (role, permission_id)
select grants.role, permission.id
from (values
    ('ADMINISTRATIVO', 'reports.read_student_roster'),
    ('DIRECTOR', 'reports.read_student_roster'),
    ('ADMINISTRATIVO', 'reports.read_regular_not_attending'),
    ('DIRECTOR', 'reports.read_regular_not_attending'),
    ('SUBDIRECTOR', 'reports.read_student_roster'),
    ('SUBDIRECTOR', 'reports.read_regular_not_attending')
) as grants (role, code)
join permission on permission.code = grants.code;

insert into role_base_permission (role_id, permission_id)
select role.id, permission.id
from role_permission
join role on role.id = role_permission.role_id
join permission on permission.id = role_permission.permission_id
where permission.code in ('reports.read_student_roster', 'reports.read_regular_not_attending');

do $$
declare
    entity_type_literals text;
begin
    select string_agg(distinct quote_literal(m[1]), ', ') into entity_type_literals
    from pg_constraint c, regexp_matches(pg_get_constraintdef(c.oid), '''([A-Z_]+)''', 'g') as m
    where c.conname = 'ck_audit_log_entity_type' and c.conrelid = 'audit_log'::regclass;
    execute 'alter table audit_log drop constraint ck_audit_log_entity_type';
    execute 'alter table audit_log add constraint ck_audit_log_entity_type check (entity_type in (' || entity_type_literals
        || ', ''STUDENT_ROSTER_LISTING'', ''REGULAR_NOT_ATTENDING_LISTING'')) not valid';
end $$;

alter table audit_log validate constraint ck_audit_log_entity_type;
