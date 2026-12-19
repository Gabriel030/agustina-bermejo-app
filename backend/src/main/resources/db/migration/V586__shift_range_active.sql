alter table shift_range add column active boolean not null default true;

insert into role_permission (role, permission_id)
select 'DIRECTOR', permission.id
from permission
where permission.code = 'academicstructure.manage_shift_ranges'
on conflict do nothing;
