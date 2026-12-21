insert into role_permission (role, permission_id)
select 'SUBDIRECTOR', permission.id
from permission
where permission.code in ('certificate.exceptions_approve', 'certificate.exceptions_reject', 'certificate.exceptions_view_all');
