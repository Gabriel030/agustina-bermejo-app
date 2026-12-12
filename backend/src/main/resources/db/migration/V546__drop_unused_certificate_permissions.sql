delete from role_permission
where permission_id in (select id from permission where code in ('certificate.approve', 'certificate.audit_view'));

delete from permission
where code in ('certificate.approve', 'certificate.audit_view');
