create table exam_debt_cap_setting (
    id smallint primary key,
    enabled boolean not null default false,
    max_overdue_installments integer not null default 0,
    version bigint not null default 0,
    updated_at timestamp(6) not null,
    updated_by_id bigint references person,
    constraint ck_exam_debt_cap_setting_single_row check (id = 1),
    constraint ck_exam_debt_cap_setting_max_overdue_installments check (max_overdue_installments between 0 and 120)
);

insert into exam_debt_cap_setting (id, enabled, max_overdue_installments, updated_at) values (1, false, 0, now());

insert into permission (code, module, description, fixed_to_director, sensitive) values
    ('billing.read_exam_debt_cap', 'billing', 'Ver el tope de deuda para inscribirse a mesas de examen', true, false),
    ('billing.change_exam_debt_cap', 'billing', 'Activar y cambiar el tope de deuda para inscribirse a mesas de examen', true, false);

insert into role_permission (role, permission_id)
select grants.role, permission.id
from (values
    ('DIRECTOR', 'billing.read_exam_debt_cap'),
    ('DIRECTOR', 'billing.change_exam_debt_cap')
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
        || ', ''EXAM_DEBT_CAP_CHANGED'')) not valid';
    execute 'alter table audit_log drop constraint ck_audit_log_entity_type';
    execute 'alter table audit_log add constraint ck_audit_log_entity_type check (entity_type in (' || entity_type_literals
        || ', ''EXAM_DEBT_CAP'')) not valid';
end $$;

alter table audit_log validate constraint ck_audit_log_action;
alter table audit_log validate constraint ck_audit_log_entity_type;
