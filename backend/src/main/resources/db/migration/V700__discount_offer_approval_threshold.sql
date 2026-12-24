create table discount_offer_approval_threshold_setting (
    id smallint not null,
    threshold_share numeric(7, 6) not null,
    updated_at timestamp not null,
    updated_by_id bigint references person (id),
    constraint pk_discount_offer_approval_threshold_setting primary key (id),
    constraint ck_discount_offer_approval_threshold_setting_singleton check (id = 1),
    constraint ck_discount_offer_approval_threshold_setting_share check (threshold_share >= 0 and threshold_share <= 1)
);

create index idx_discount_offer_approval_threshold_setting_updated_by on discount_offer_approval_threshold_setting (updated_by_id) where updated_by_id is not null;

insert into discount_offer_approval_threshold_setting (id, threshold_share, updated_at) values (1, 1, now());

update permission set fixed_to_director = false where code = 'crm.approve_discount_offer';

insert into permission (code, module, description, fixed_to_director, sensitive) values
    ('crm.configure_discount_offer_threshold', 'crm', 'Fijar hasta qué porcentaje de descuento puede aprobar una oferta quien tiene el permiso de ofertas', true, false),
    ('crm.approve_discount_offer_above_threshold', 'crm', 'Aprobar una oferta de descuento cuyo porcentaje supera el umbral de aprobación por permiso', true, false);

insert into role_permission (role, permission_id)
select grants.role, permission.id
from (values
    ('DIRECTOR', 'crm.configure_discount_offer_threshold'),
    ('DIRECTOR', 'crm.approve_discount_offer_above_threshold')
) as grants (role, code)
join permission on permission.code = grants.code;

insert into role_base_permission (role_id, permission_id)
select role.id, permission.id
from role
join permission on permission.code in ('crm.configure_discount_offer_threshold', 'crm.approve_discount_offer_above_threshold')
where role.name = 'DIRECTOR';

do $$
declare
    action_literals text;
begin
    select string_agg(distinct quote_literal(m[1]), ', ') into action_literals
    from pg_constraint c, regexp_matches(pg_get_constraintdef(c.oid), '''([A-Z_]+)''', 'g') as m
    where c.conname = 'ck_audit_log_action' and c.conrelid = 'audit_log'::regclass;
    execute 'alter table audit_log drop constraint ck_audit_log_action';
    execute 'alter table audit_log add constraint ck_audit_log_action check (action in (' || action_literals
        || ', ''DISCOUNT_OFFER_THRESHOLD_CHANGED'')) not valid';
end $$;

alter table audit_log validate constraint ck_audit_log_action;
