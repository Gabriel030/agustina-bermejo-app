import { grantedByRole, pluralize } from '@/features/permissions/lib/permissionGrid';
import { roleLabel } from '@/lib/activeRole';

export const ROLE_CHANGE_STEPS = [
  { key: 'choose', label: 'Cambios' },
  { key: 'confirm', label: 'Confirmar' },
];

export const TEACHING_KIND_LABELS = {
  COMMISSION: 'Comisión',
  OPEN_CLOSURE_REPORT: 'Acta abierta',
  EXAM_BOARD: 'Mesa de examen',
};

export const staffFullName = (person) => `${person.apellido}, ${person.nombre}`;

export const staffRolesLabel = (roles, labelOf = roleLabel) => roles.map((role) => labelOf(role)).join(', ');

export const sameRoleSet = (left, right) => left.length === right.length && left.every((role) => right.includes(role));

export function peopleByRole(people) {
  const byRole = new Map();
  (people ?? []).forEach((person) => person.roles.forEach((role) => byRole.set(role, [...(byRole.get(role) ?? []), person])));
  return byRole;
}

export function entryRole(roles, catalog) {
  const order = new Map((catalog ?? []).map((role) => [role.code, role.displayOrder]));
  const rank = (role) => order.get(role) ?? Number.MAX_SAFE_INTEGER;
  return [...roles].sort((left, right) => rank(left) - rank(right))[0];
}

function permissionCountRow({ role, impact, grid }) {
  const gained = impact.gainedPermissions.length;
  const lost = impact.lostPermissions.length;
  const currentCount = grantedByRole(grid).get(role)?.size;
  const hasCurrentCount = currentCount !== undefined;
  const unchanged = gained === 0 && lost === 0;
  return {
    key: 'permissions',
    label: 'Permisos',
    today: hasCurrentCount ? pluralize(currentCount, 'permiso', 'permisos') : null,
    next: hasCurrentCount ? pluralize(currentCount - lost + gained, 'permiso', 'permisos') : null,
    difference: unchanged ? 'Sin diferencia' : `+${gained} / −${lost}`,
    unchanged,
  };
}

export function buildRoleChangeRows({ fromRoles, toRoles, entryFrom, entryTo, impact, grid, labelOf = roleLabel }) {
  const permissions = permissionCountRow({ role: entryFrom, impact, grid });
  if (fromRoles.length === 1 && toRoles.length === 1) {
    return [{ key: 'role', label: 'Rol', today: labelOf(entryFrom), next: labelOf(entryTo), difference: 'Cambia' }, permissions];
  }
  const sameEntry = entryFrom === entryTo;
  return [
    { key: 'role', label: 'Roles', today: staffRolesLabel(fromRoles, labelOf), next: staffRolesLabel(toRoles, labelOf), difference: 'Cambia' },
    { key: 'entryRole', label: 'Rol al ingresar', today: labelOf(entryFrom), next: labelOf(entryTo), difference: sameEntry ? 'Sin diferencia' : 'Cambia', unchanged: sameEntry },
    permissions,
  ];
}
