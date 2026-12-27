insert into permission (code, module, description, fixed_to_director, sensitive) values
    ('academicstructure.assign_subject_evaluation_scheme', 'academicstructure', 'Asignar un esquema de evaluación a varias materias a la vez', false, false);

insert into role_permission (role, permission_id)
select grants.role, permission.id
from (values
    ('DIRECTOR', 'academicstructure.assign_subject_evaluation_scheme'),
    ('ADMINISTRATIVO', 'academicstructure.assign_subject_evaluation_scheme')
) as grants (role, code)
join permission on permission.code = grants.code;

insert into role_base_permission (role_id, permission_id)
select role.id, permission.id
from role
join permission on permission.code = 'academicstructure.assign_subject_evaluation_scheme'
where role.name in ('DIRECTOR', 'ADMINISTRATIVO');

do $$
declare
    action_literals text;
begin
    select string_agg(distinct quote_literal(m[1]), ', ') into action_literals
    from pg_constraint c, regexp_matches(pg_get_constraintdef(c.oid), '''([A-Z_]+)''', 'g') as m
    where c.conname = 'ck_audit_log_action' and c.conrelid = 'audit_log'::regclass;
    execute 'alter table audit_log drop constraint ck_audit_log_action';
    execute 'alter table audit_log add constraint ck_audit_log_action check (action in (' || action_literals
        || ', ''SUBJECT_EVALUATION_SCHEME_CHANGED'')) not valid';
end $$;

alter table audit_log validate constraint ck_audit_log_action;
