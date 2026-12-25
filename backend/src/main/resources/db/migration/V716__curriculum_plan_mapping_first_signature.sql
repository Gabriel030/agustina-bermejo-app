alter table curriculum_plan_mapping
    add column submitted_by_id bigint,
    add column submitted_at timestamp,
    add column returned_by_id bigint,
    add column returned_at timestamp,
    add column returned_notes varchar(1000);

alter table curriculum_plan_mapping
    add constraint fk_curriculum_plan_mapping_submitted_by foreign key (submitted_by_id) references person (id),
    add constraint fk_curriculum_plan_mapping_returned_by foreign key (returned_by_id) references person (id);

create index idx_curriculum_plan_mapping_submitted_by on curriculum_plan_mapping (submitted_by_id);
create index idx_curriculum_plan_mapping_returned_by on curriculum_plan_mapping (returned_by_id);

alter table curriculum_plan_mapping drop constraint curriculum_plan_mapping_status_enum;
alter table curriculum_plan_mapping add constraint curriculum_plan_mapping_status_enum
    check (status in ('DRAFT', 'SUBMITTED', 'PUBLISHED', 'SUPERSEDED'));

alter table curriculum_plan_mapping drop constraint ck_curriculum_plan_mapping_publication;
alter table curriculum_plan_mapping add constraint ck_curriculum_plan_mapping_publication check (
    status in ('DRAFT', 'SUBMITTED') or (published_by_id is not null and published_at is not null));

alter table curriculum_plan_mapping add constraint ck_curriculum_plan_mapping_submission check (
    (submitted_by_id is null) = (submitted_at is null)
    and (status <> 'SUBMITTED' or submitted_by_id is not null));

alter table curriculum_plan_mapping add constraint ck_curriculum_plan_mapping_return check (
    (returned_by_id is null) = (returned_at is null)
    and (returned_by_id is null) = (returned_notes is null));

drop index uk_curriculum_plan_mapping_one_draft;
create unique index uk_curriculum_plan_mapping_one_open_draft
    on curriculum_plan_mapping (from_plan_id, to_plan_id) where status in ('DRAFT', 'SUBMITTED');

do $$
declare
    action_literals text;
begin
    select string_agg(distinct quote_literal(m[1]), ', ') into action_literals
    from pg_constraint c, regexp_matches(pg_get_constraintdef(c.oid), '''([A-Z_]+)''', 'g') as m
    where c.conname = 'ck_audit_log_action' and c.conrelid = 'audit_log'::regclass;
    execute 'alter table audit_log drop constraint ck_audit_log_action';
    execute 'alter table audit_log add constraint ck_audit_log_action check (action in (' || action_literals
        || ', ''PLAN_MAPPING_SUBMITTED'', ''PLAN_MAPPING_RETURNED'')) not valid';
end $$;

alter table audit_log validate constraint ck_audit_log_action;

insert into permission (code, module, description, fixed_to_director, sensitive) values
    ('academicstructure.resolution_apply', 'academicstructure', 'Publicar o devolver con observaciones el mapeo de materias entre dos planes (primera firma de la resolución)', false, false);

insert into role_permission (role, permission_id)
select 'DIRECTOR', permission.id
from permission
where permission.code = 'academicstructure.resolution_apply';
