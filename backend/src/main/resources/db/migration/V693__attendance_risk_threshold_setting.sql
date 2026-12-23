create table attendance_risk_threshold_setting (
    id smallint not null,
    near_limit_share numeric(7, 6) not null,
    updated_at timestamp not null,
    updated_by_id bigint references person (id),
    constraint pk_attendance_risk_threshold_setting primary key (id),
    constraint ck_attendance_risk_threshold_setting_singleton check (id = 1),
    constraint ck_attendance_risk_threshold_setting_share check (near_limit_share >= 0.01 and near_limit_share <= 1)
);

create index idx_attendance_risk_threshold_setting_updated_by on attendance_risk_threshold_setting (updated_by_id) where updated_by_id is not null;

insert into attendance_risk_threshold_setting (id, near_limit_share, updated_at) values (1, 0.8, now());

insert into permission (code, module, description, fixed_to_director, sensitive) values
    ('attendance.configure_risk_threshold', 'attendance', 'Fijar qué porcentaje de las inasistencias permitidas marca a un alumno como cerca del máximo', false, false);

insert into role_permission (role, permission_id)
select grants.role, permission.id
from (values
    ('DIRECTOR', 'attendance.configure_risk_threshold'),
    ('SUBDIRECTOR', 'attendance.configure_risk_threshold')
) as grants (role, code)
join permission on permission.code = grants.code;

insert into role_base_permission (role_id, permission_id)
select role.id, permission.id
from role
join permission on permission.code = 'attendance.configure_risk_threshold'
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
        || ', ''ATTENDANCE_RISK_THRESHOLD_CHANGED'')) not valid';
end $$;

alter table audit_log validate constraint ck_audit_log_action;
