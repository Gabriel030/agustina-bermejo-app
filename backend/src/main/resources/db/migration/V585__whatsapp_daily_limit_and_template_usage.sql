create table whatsapp_api_limit (
    id smallint primary key,
    daily_limit integer,
    updated_at timestamp,
    updated_by_id bigint,
    constraint ck_whatsapp_api_limit_single_row check (id = 1),
    constraint ck_whatsapp_api_limit_range check (daily_limit is null or daily_limit between 1 and 1000)
);

insert into whatsapp_api_limit (id) values (1);

alter table whatsapp_template_mapping add column template_usage varchar(20) not null default 'INSTITUTIONAL';
alter table whatsapp_template_mapping add constraint whatsapp_template_mapping_template_usage_enum
    check (template_usage in ('ACADEMIC', 'ADMISSION', 'COLLECTIONS', 'INSTITUTIONAL')) not valid;

do $$
declare
    action_literals text;
begin
    select string_agg(distinct quote_literal(m[1]), ', ') into action_literals
    from pg_constraint c, regexp_matches(pg_get_constraintdef(c.oid), '''([A-Z_]+)''', 'g') as m
    where c.conname = 'ck_audit_log_action' and c.conrelid = 'audit_log'::regclass;
    execute 'alter table audit_log drop constraint ck_audit_log_action';
    execute 'alter table audit_log add constraint ck_audit_log_action check (action in (' || action_literals
        || ', ''WHATSAPP_DAILY_LIMIT_CHANGED'')) not valid';
end $$;

alter table audit_log validate constraint ck_audit_log_action;
alter table whatsapp_template_mapping validate constraint whatsapp_template_mapping_template_usage_enum;
