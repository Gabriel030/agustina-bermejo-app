drop table permission_discrepancy_counter;
drop table permission_module_mode;

delete from role_permission
where permission_id in (select id from permission where code in ('identity.manage_permission_modes', 'identity.read_permission_discrepancies'));

delete from permission
where code in ('identity.manage_permission_modes', 'identity.read_permission_discrepancies');
