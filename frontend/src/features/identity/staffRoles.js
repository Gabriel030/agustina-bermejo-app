export const STAFF_ROLE_LABELS = {
  DOCENTE: 'Docente',
  PRECEPTOR: 'Preceptor',
  ADMINISTRATIVO: 'Administrativo',
  SUBDIRECTOR: 'Subdirector',
};

const MANAGEABLE_STAFF_ROLES_BY_ACTOR = {
  ADMINISTRATIVO: ['DOCENTE', 'PRECEPTOR'],
  SUBDIRECTOR: ['DOCENTE', 'PRECEPTOR'],
  DIRECTOR: ['ADMINISTRATIVO', 'SUBDIRECTOR'],
};

export function manageableStaffRoles(actorRoles) {
  return [...new Set((actorRoles ?? []).flatMap((role) => MANAGEABLE_STAFF_ROLES_BY_ACTOR[role] ?? []))];
}

export function canManageStaffRoles(actorRoles, staffRoles) {
  const manageable = manageableStaffRoles(actorRoles);
  return Boolean(staffRoles?.length) && staffRoles.every((role) => manageable.includes(role));
}
