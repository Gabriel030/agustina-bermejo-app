create table monthly_run_cancellation_preview (
    id bigserial primary key,
    monthly_invoice_run_id bigint not null references monthly_invoice_run (id),
    created_by_person_id bigint not null,
    created_at timestamp not null,
    expires_at timestamp not null,
    fingerprint varchar(64) not null,
    cancellable_invoice_ids bigint[] not null,
    skipped_count integer not null,
    executed_at timestamp,
    executed_by_person_id bigint,
    reason varchar(500),
    cancelled_invoice_ids bigint[],
    credit_note_ids bigint[],
    constraint ck_monthly_run_cancellation_preview_executed check (
        (executed_at is null and executed_by_person_id is null and reason is null and cancelled_invoice_ids is null and credit_note_ids is null)
        or (executed_at is not null and executed_by_person_id is not null and reason is not null and cancelled_invoice_ids is not null and credit_note_ids is not null))
);

create index idx_monthly_run_cancellation_preview_run on monthly_run_cancellation_preview (monthly_invoice_run_id);

insert into permission (code, module, description, fixed_to_director, sensitive) values
    ('billing.preview_monthly_run_cancellation', 'billing', 'Ver qué facturas de una corrida mensual se anularían y cuáles quedan sin tocar. Solo el Director; no se puede delegar', true, true),
    ('billing.cancel_monthly_run_invoices', 'billing', 'Anular por lote las facturas impagas de una corrida mensual con notas de crédito. Solo el Director; no se puede delegar', true, true);

insert into role_permission (role, permission_id)
select 'DIRECTOR', id from permission
where code in ('billing.preview_monthly_run_cancellation', 'billing.cancel_monthly_run_invoices');

do $$
declare
    operation_literals text;
    action_literals text;
    entity_type_literals text;
begin
    select string_agg(distinct quote_literal(m[1]), ', ') into operation_literals
    from pg_constraint c, regexp_matches(pg_get_constraintdef(c.oid), '''([A-Z_]+)''', 'g') as m
    where c.conname = 'authorization_request_operation_type_enum' and c.conrelid = 'authorization_request'::regclass;
    select string_agg(distinct quote_literal(m[1]), ', ') into action_literals
    from pg_constraint c, regexp_matches(pg_get_constraintdef(c.oid), '''([A-Z_]+)''', 'g') as m
    where c.conname = 'ck_audit_log_action' and c.conrelid = 'audit_log'::regclass;
    select string_agg(distinct quote_literal(m[1]), ', ') into entity_type_literals
    from pg_constraint c, regexp_matches(pg_get_constraintdef(c.oid), '''([A-Z_]+)''', 'g') as m
    where c.conname = 'ck_audit_log_entity_type' and c.conrelid = 'audit_log'::regclass;
    execute 'alter table authorization_request drop constraint authorization_request_operation_type_enum';
    execute 'alter table authorization_request add constraint authorization_request_operation_type_enum check (operation_type in (' || operation_literals
        || ', ''CANCEL_MONTHLY_RUN_INVOICES'')) not valid';
    execute 'alter table audit_log drop constraint ck_audit_log_action';
    execute 'alter table audit_log drop constraint ck_audit_log_entity_type';
    execute 'alter table audit_log add constraint ck_audit_log_action check (action in (' || action_literals
        || ', ''MONTHLY_RUN_INVOICES_CANCELLED'')) not valid';
    execute 'alter table audit_log add constraint ck_audit_log_entity_type check (entity_type in (' || entity_type_literals
        || ', ''MONTHLY_INVOICE_RUN'')) not valid';
end $$;

alter table authorization_request validate constraint authorization_request_operation_type_enum;
alter table audit_log validate constraint ck_audit_log_action;
alter table audit_log validate constraint ck_audit_log_entity_type;
