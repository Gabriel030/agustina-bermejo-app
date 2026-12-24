alter table role_manages add column can_assign boolean not null default true;

update role_manages
set can_assign = false
where actor_role_id = (select id from role where name = 'DIRECTOR')
  and target_role_id in (select id from role where name in ('DOCENTE', 'PRECEPTOR'));
