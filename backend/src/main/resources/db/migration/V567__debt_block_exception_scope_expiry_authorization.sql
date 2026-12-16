alter table debt_block_exception
    add column term_id bigint references term (id),
    add column expires_at timestamp(6),
    add column expired_at timestamp(6),
    add column granted_by_director boolean not null default false;

update debt_block_exception set expired_at = now() where revoked_at is null;

alter table debt_block_exception
    add constraint ck_debt_block_exception_closure check (revoked_at is null or expired_at is null);

drop index uq_debt_block_exception_active;

create unique index uq_debt_block_exception_active on debt_block_exception (student_id, context) where revoked_at is null and expired_at is null;

create index idx_debt_block_exception_term on debt_block_exception (term_id);

update permission set sensitive = true where code in ('billing.grant_debt_block_exception', 'billing.revoke_debt_block_exception');

do $$
declare
    operation_literals text;
    action_literals text;
begin
    select string_agg(distinct quote_literal(m[1]), ', ') into operation_literals
    from pg_constraint c, regexp_matches(pg_get_constraintdef(c.oid), '''([A-Z_]+)''', 'g') as m
    where c.conname = 'authorization_request_operation_type_enum' and c.conrelid = 'authorization_request'::regclass;
    select string_agg(distinct quote_literal(m[1]), ', ') into action_literals
    from pg_constraint c, regexp_matches(pg_get_constraintdef(c.oid), '''([A-Z_]+)''', 'g') as m
    where c.conname = 'ck_audit_log_action' and c.conrelid = 'audit_log'::regclass;
    execute 'alter table authorization_request drop constraint authorization_request_operation_type_enum';
    execute 'alter table authorization_request add constraint authorization_request_operation_type_enum check (operation_type in (' || operation_literals
        || ', ''GRANT_DEBT_BLOCK_EXCEPTION'')) not valid';
    execute 'alter table audit_log drop constraint ck_audit_log_action';
    execute 'alter table audit_log add constraint ck_audit_log_action check (action in (' || action_literals
        || ', ''DEBT_BLOCK_EXCEPTION_EXPIRED'')) not valid';
end $$;

alter table authorization_request validate constraint authorization_request_operation_type_enum;
alter table audit_log validate constraint ck_audit_log_action;
