insert into permission (code, module, description, fixed_to_director, sensitive) values
    ('identity.export_students', 'identity', 'Exportar el padrón de alumnos a Excel o PDF', false, false),
    ('identity.export_personal_data', 'identity', 'Incluir DNI, teléfono, domicilio y fecha de nacimiento en las exportaciones de listados', false, true),
    ('enrollment.export_prospects', 'enrollment', 'Exportar el listado de interesados a Excel o PDF', false, false),
    ('enrollment.export_program_applications', 'enrollment', 'Exportar las solicitudes de ingreso a Excel o PDF', false, false);

insert into role_permission (role, permission_id)
select grants.role, permission.id
from (values
    ('ADMINISTRATIVO', 'identity.export_students'),
    ('DIRECTOR', 'identity.export_students'),
    ('DIRECTOR', 'identity.export_personal_data'),
    ('ADMINISTRATIVO', 'enrollment.export_prospects'),
    ('DIRECTOR', 'enrollment.export_prospects'),
    ('ADMINISTRATIVO', 'enrollment.export_program_applications'),
    ('DIRECTOR', 'enrollment.export_program_applications')
) as grants (role, code)
join permission on permission.code = grants.code;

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
        || ', ''LISTING_EXPORTED'')) not valid';
    execute 'alter table audit_log drop constraint ck_audit_log_entity_type';
    execute 'alter table audit_log add constraint ck_audit_log_entity_type check (entity_type in (' || entity_type_literals
        || ', ''STUDENT_LISTING'', ''PROSPECT_LISTING'', ''PROGRAM_APPLICATION_LISTING'')) not valid';
end $$;

alter table audit_log validate constraint ck_audit_log_action;
alter table audit_log validate constraint ck_audit_log_entity_type;
