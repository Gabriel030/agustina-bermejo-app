create table exam_board_settings (
    id smallint not null,
    registration_closes_days_before integer not null,
    default_president_mode varchar(30) not null,
    updated_at timestamp not null,
    updated_by_id bigint references person (id),
    constraint pk_exam_board_settings primary key (id),
    constraint ck_exam_board_settings_singleton check (id = 1),
    constraint ck_exam_board_settings_days check (registration_closes_days_before >= 0 and registration_closes_days_before <= 60),
    constraint exam_board_settings_default_president_mode_enum check (default_president_mode in ('SUBJECT_LEAD_INSTRUCTOR', 'NONE'))
);

create index idx_exam_board_settings_updated_by on exam_board_settings (updated_by_id) where updated_by_id is not null;

insert into exam_board_settings (id, registration_closes_days_before, default_president_mode, updated_at)
values (1, 2, 'NONE', now());

alter table exam_board_registration add column manual_reason varchar(500);
alter table exam_board_registration add column manual_actor_person_id bigint references person (id);
alter table exam_board_registration add constraint ck_exam_board_registration_manual_pair
    check ((manual_reason is null) = (manual_actor_person_id is null));

create index ix_ebr_manual_actor on exam_board_registration (manual_actor_person_id) where manual_actor_person_id is not null;

create table exam_board_registration_skipped_check (
    registration_id bigint not null references exam_board_registration (id) on delete cascade,
    check_code varchar(30) not null,
    primary key (registration_id, check_code),
    constraint exam_board_registration_skipped_check_check_code_enum check (check_code in ('PREREQUISITES', 'REGISTRATION_WINDOW'))
);

insert into permission (code, module, description, fixed_to_director, sensitive) values
    ('evaluation.configure_exam_board_settings', 'evaluation', 'Fijar los días de antelación para cerrar la inscripción a mesas y el presidente por defecto del tribunal', false, false);

insert into role_permission (role, permission_id)
select grants.role, permission.id
from (values
    ('DIRECTOR', 'evaluation.configure_exam_board_settings'),
    ('SUBDIRECTOR', 'evaluation.configure_exam_board_settings')
) as grants (role, code)
join permission on permission.code = grants.code;

insert into role_base_permission (role_id, permission_id)
select role.id, permission.id
from role
join permission on permission.code = 'evaluation.configure_exam_board_settings'
where role.name in ('DIRECTOR', 'SUBDIRECTOR');

do $$
declare
    action_literals text;
begin
    select string_agg(distinct quote_literal(m[1]), ', ') into action_literals
    from pg_constraint c, regexp_matches(pg_get_constraintdef(c.oid), '''([A-Z_]+)''', 'g') as m
    where c.conname = 'ck_audit_log_action' and c.conrelid = 'audit_log'::regclass;
    execute 'alter table audit_log drop constraint ck_audit_log_action';
    execute 'alter table audit_log add constraint ck_audit_log_action check (action in (' || action_literals
        || ', ''EXAM_BOARD_SETTINGS_CHANGED'')) not valid';
end $$;

alter table audit_log validate constraint ck_audit_log_action;
