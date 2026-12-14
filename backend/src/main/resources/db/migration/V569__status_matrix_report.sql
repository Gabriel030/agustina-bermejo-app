insert into permission (code, module, description, fixed_to_director, sensitive) values
    ('reports.read_status_matrix', 'reports', 'Ver la matriz de estados por materia de los alumnos de un plan', false, false),
    ('reports.export', 'reports', 'Exportar reportes académicos a Excel o PDF', false, false);

insert into role_permission (role, permission_id)
select grants.role, permission.id
from (values
    ('ADMINISTRATIVO', 'reports.read_status_matrix'),
    ('DIRECTOR', 'reports.read_status_matrix'),
    ('ADMINISTRATIVO', 'reports.export'),
    ('DIRECTOR', 'reports.export')
) as grants (role, code)
join permission on permission.code = grants.code;

do $$
declare
    entity_type_literals text;
begin
    select string_agg(distinct quote_literal(m[1]), ', ') into entity_type_literals
    from pg_constraint c, regexp_matches(pg_get_constraintdef(c.oid), '''([A-Z_]+)''', 'g') as m
    where c.conname = 'ck_audit_log_entity_type' and c.conrelid = 'audit_log'::regclass;
    execute 'alter table audit_log drop constraint ck_audit_log_entity_type';
    execute 'alter table audit_log add constraint ck_audit_log_entity_type check (entity_type in (' || entity_type_literals
        || ', ''STATUS_MATRIX_LISTING'')) not valid';
end $$;

alter table audit_log validate constraint ck_audit_log_entity_type;
