update role_manages
set can_assign = true
where actor_role_id = (select id from role where name = 'DIRECTOR')
  and target_role_id in (select id from role where name in ('DOCENTE', 'PRECEPTOR'));
