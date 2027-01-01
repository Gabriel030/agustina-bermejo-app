import { createContext, useContext } from 'react';
import { ROLE_LABELS, roleLabel } from '@/lib/activeRole';
import { DIRECTOR_ROLE } from '@/features/permissions/lib/permissionGrid';

export { DIRECTOR_ROLE };
export const MANAGE_ROLES_PERMISSION = 'identity.manage_roles';

export const ROLE_TRAITS = [
  { key: 'teaches', label: 'Dicta materias', hint: 'Puede figurar como docente de una comisión.' },
  { key: 'admitsPreceptorAssignment', label: 'Se asigna como preceptor', hint: 'Puede quedar a cargo de comisiones como preceptor.' },
  { key: 'assignableAsOwner', label: 'Puede ser responsable de un área', hint: 'Aparece como opción al elegir responsables.' },
];

export function catalogRoleLabel(role) {
  return role.code === DIRECTOR_ROLE ? ROLE_LABELS.DIRECTOR : role.label;
}

export function labelResolver(roles) {
  const byCode = new Map((roles ?? []).map((role) => [role.code, catalogRoleLabel(role)]));
  return (code) => byCode.get(code) ?? roleLabel(code);
}

export const RoleLabelContext = createContext(roleLabel);

export const useRoleLabel = () => useContext(RoleLabelContext);

export function gridColumns(grid, roles) {
  const present = new Map(grid.roles.map((entry) => [entry.role, entry]));
  return [...(roles ?? [])]
    .filter((role) => present.has(role.code))
    .sort((left, right) => left.displayOrder - right.displayOrder)
    .map((role) => ({ ...role, id: role.code, label: catalogRoleLabel(role), extendedPersonCount: present.get(role.code).extendedPersonCount ?? 0 }));
}

export function assignableRoles(roles) {
  return [...(roles ?? [])]
    .filter((role) => role.staff && role.code !== DIRECTOR_ROLE)
    .sort((left, right) => left.displayOrder - right.displayOrder)
    .map((role) => ({ id: role.code, label: role.label }));
}

export function differencesByRole(grid) {
  const byRole = new Map();
  grid.roles.forEach(({ role, addedPermissionCodes, removedPermissionCodes }) => {
    const differences = new Map();
    (addedPermissionCodes ?? []).forEach((code) => differences.set(code, 'ADDED'));
    (removedPermissionCodes ?? []).forEach((code) => differences.set(code, 'REMOVED'));
    byRole.set(role, differences);
  });
  return byRole;
}

export const DIFFERENCE_LABELS = { ADDED: 'Agregado', REMOVED: 'Quitado' };
