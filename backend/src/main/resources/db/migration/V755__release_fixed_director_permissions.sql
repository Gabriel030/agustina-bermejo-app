update permission
set fixed_to_director = false,
    sensitive = true,
    description = regexp_replace(description, '\. Solo el Director; no se puede delegar$', '')
where fixed_to_director
  and code not in (
    'identity.manage_permission_grid',
    'identity.manage_person_permissions',
    'identity.read_person_permissions',
    'identity.change_staff_role',
    'graduation.review_imported_certificate',
    'organization.delegate',
    'organization.manage_chart');

update permission
set director_irrevocable = true
where code in ('identity.manage_permission_grid', 'identity.read_permission_grid');
