delete from permission_module_mode;

alter table permission_module_mode alter column mode set default 'ENFORCE';
