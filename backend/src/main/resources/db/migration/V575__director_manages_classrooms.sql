insert into role_permission (role, permission_id)
select 'DIRECTOR', permission.id
from permission
where permission.code in ('academicstructure.manage_classrooms', 'academicstructure.read_classroom_occupancy')
on conflict do nothing;

update permission
set description = 'Crear, editar, desactivar y reactivar aulas'
where code = 'academicstructure.manage_classrooms';
