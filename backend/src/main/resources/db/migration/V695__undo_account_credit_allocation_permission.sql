insert into permission (code, module, description, fixed_to_director, sensitive) values
    ('billing.undo_account_credit_allocation', 'billing', 'Deshacer una imputación suelta de saldo a favor a una factura', false, true);

insert into role_permission (role, permission_id)
select 'DIRECTOR', permission.id
from permission
where permission.code = 'billing.undo_account_credit_allocation';

do $$
declare
    operation_literals text;
begin
    select string_agg(distinct quote_literal(m[1]), ', ') into operation_literals
    from pg_constraint c, regexp_matches(pg_get_constraintdef(c.oid), '''([A-Z_]+)''', 'g') as m
    where c.conname = 'authorization_request_operation_type_enum' and c.conrelid = 'authorization_request'::regclass;
    execute 'alter table authorization_request drop constraint authorization_request_operation_type_enum';
    execute 'alter table authorization_request add constraint authorization_request_operation_type_enum check (operation_type in (' || operation_literals
        || ', ''UNDO_ACCOUNT_CREDIT_ALLOCATION'')) not valid';
end $$;

alter table authorization_request validate constraint authorization_request_operation_type_enum;
