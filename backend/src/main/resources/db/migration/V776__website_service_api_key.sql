create table service_api_key (
    id            bigserial primary key,
    key_id        varchar(32)  not null,
    secret_hash   varchar(64)  not null,
    name          varchar(100) not null,
    scope         varchar(20)  not null,
    created_at    timestamp    not null,
    created_by_id bigint       not null references person (id),
    expires_at    timestamp    not null,
    revoked_at    timestamp,
    last_used_at  timestamp,
    constraint service_api_key_key_id_unique unique (key_id),
    constraint service_api_key_scope_enum check (scope in ('CATALOG_READ', 'INTAKE_WRITE'))
);

create index service_api_key_created_by_idx on service_api_key (created_by_id);

alter table platform_feature drop constraint platform_feature_code_enum;
alter table platform_feature
    add constraint platform_feature_code_enum check (code in ('ANALYTICS', 'BILLING', 'BILLING_NOTIFICATIONS', 'CHAT', 'CRM', 'EXTERNAL_BILLING', 'FISCAL_INVOICING', 'PAYMENT_METHOD_BANK_TRANSFER', 'PAYMENT_METHOD_CASH', 'PAYMENT_METHOD_GATEWAY', 'WEBSITE'));

alter table feature_change_log drop constraint feature_change_log_code_enum;
alter table feature_change_log
    add constraint feature_change_log_code_enum check (code in ('ANALYTICS', 'BILLING', 'BILLING_NOTIFICATIONS', 'CHAT', 'CRM', 'EXTERNAL_BILLING', 'FISCAL_INVOICING', 'PAYMENT_METHOD_BANK_TRANSFER', 'PAYMENT_METHOD_CASH', 'PAYMENT_METHOD_GATEWAY', 'WEBSITE'));

insert into platform_feature (code, enabled, mode, version, updated_at) values
    ('WEBSITE', false, null, 0, now());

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
        || ', ''SERVICE_API_KEY_ISSUED'', ''SERVICE_API_KEY_REVOKED'')) not valid';
    execute 'alter table audit_log drop constraint ck_audit_log_entity_type';
    execute 'alter table audit_log add constraint ck_audit_log_entity_type check (entity_type in (' || entity_type_literals
        || ', ''SERVICE_API_KEY'')) not valid';
end $$;

alter table audit_log validate constraint ck_audit_log_action;
alter table audit_log validate constraint ck_audit_log_entity_type;
