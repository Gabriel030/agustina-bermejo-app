import { PLATFORM_ROLE, ROLE_ORDER } from '@/lib/activeRole';

const TEACHING_SIDE_ROLES = ['DOCENTE', 'PRECEPTOR'];

const MANAGEABLE_STAFF_ROLES_BY_ACTOR = {
  ADMINISTRATIVO: TEACHING_SIDE_ROLES,
  SUBDIRECTOR: TEACHING_SIDE_ROLES,
  DIRECTOR: [...TEACHING_SIDE_ROLES, 'ADMINISTRATIVO', 'SUBDIRECTOR'],
};

const isCustomRole = (role) => !ROLE_ORDER.includes(role) && role !== PLATFORM_ROLE;

function customStaffRoleCodes(catalogRoles) {
  return [...catalogRoles]
    .filter((role) => role.staff && !role.system && isCustomRole(role.code))
    .sort((left, right) => left.displayOrder - right.displayOrder)
    .map((role) => role.code);
}

export function manageableStaffRoles(actorRoles, catalogRoles = []) {
  const builtIn = (actorRoles ?? []).flatMap((role) => MANAGEABLE_STAFF_ROLES_BY_ACTOR[role] ?? []);
  const custom = actorRoles?.includes('DIRECTOR') ? customStaffRoleCodes(catalogRoles) : [];
  return [...new Set([...builtIn, ...custom])];
}

export function canManageStaffRoles(actorRoles, staffRoles) {
  const manageable = manageableStaffRoles(actorRoles);
  const managesCustom = Boolean(actorRoles?.includes('DIRECTOR'));
  return Boolean(staffRoles?.length) && staffRoles.every((role) => manageable.includes(role) || (managesCustom && isCustomRole(role)));
}
