insert into role_permission (role, role_id, permission_id)
select 'SUBDIRECTOR', subdirector.id, administrativo_grant.permission_id
from role_permission administrativo_grant
join permission on permission.id = administrativo_grant.permission_id
cross join (select id from role where name = 'SUBDIRECTOR') subdirector
where administrativo_grant.role = 'ADMINISTRATIVO'
  and permission.code not in (
      'identity.read_student_withdrawal_reason',
      'document.debt-exception.issue',
      'academicstructure.manage_preceptor_coverage')
on conflict do nothing;

insert into role_base_permission (role_id, permission_id)
select subdirector.id, administrativo_grant.permission_id
from role_permission administrativo_grant
join permission on permission.id = administrativo_grant.permission_id
cross join (select id from role where name = 'SUBDIRECTOR') subdirector
where administrativo_grant.role = 'ADMINISTRATIVO'
  and permission.code not in (
      'identity.read_student_withdrawal_reason',
      'document.debt-exception.issue',
      'academicstructure.manage_preceptor_coverage')
on conflict do nothing;
