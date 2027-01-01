import { ROLE_ORDER, isCustomRole } from '@/lib/activeRole';

const [DIRECTOR_ROLE] = ROLE_ORDER;
const TEACHING_SIDE_ROLES = ['DOCENTE', 'PRECEPTOR'];

const MANAGEABLE_STAFF_ROLES_BY_ACTOR = {
  ADMINISTRATIVO: TEACHING_SIDE_ROLES,
  SUBDIRECTOR: TEACHING_SIDE_ROLES,
  DIRECTOR: [...TEACHING_SIDE_ROLES, 'ADMINISTRATIVO', 'SUBDIRECTOR'],
};

function customStaffRoleCodes(catalogRoles) {
  return [...catalogRoles]
    .filter((role) => role.staff && !role.system && isCustomRole(role.code))
    .sort((left, right) => left.displayOrder - right.displayOrder)
    .map((role) => role.code);
}

export function manageableStaffRoles(actorRoles, catalogRoles = []) {
  const builtIn = (actorRoles ?? []).flatMap((role) => MANAGEABLE_STAFF_ROLES_BY_ACTOR[role] ?? []);
  const custom = actorRoles?.includes(DIRECTOR_ROLE) ? customStaffRoleCodes(catalogRoles) : [];
  return [...new Set([...builtIn, ...custom])];
}

export function canManageStaffRoles(actorRoles, staffRoles) {
  const manageable = manageableStaffRoles(actorRoles);
  const managesCustom = Boolean(actorRoles?.includes(DIRECTOR_ROLE));
  return Boolean(staffRoles?.length) && staffRoles.every((role) => manageable.includes(role) || (managesCustom && isCustomRole(role)));
}
