insert into permission (code, module, description, fixed_to_director, sensitive) values
    ('billing.undo_account_credit_allocation', 'billing', 'Deshacer una imputación suelta de saldo a favor a una factura', false, true);

insert into role_permission (role, permission_id)
select 'DIRECTOR', permission.id
from permission
where permission.code = 'billing.undo_account_credit_allocation';
