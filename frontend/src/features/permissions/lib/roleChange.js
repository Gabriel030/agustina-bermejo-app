import { DIRECTOR_ROLE, GRID_ROLES, grantedByRole, pluralize, roleLabel } from '@/features/permissions/lib/permissionGrid';

export const ASSIGNABLE_ROLES = GRID_ROLES.filter((role) => role.id !== DIRECTOR_ROLE);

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

export const staffRolesLabel = (roles) => roles.map(roleLabel).join(', ');

export function peopleByRole(people) {
  const byRole = new Map();
  (people ?? []).forEach((person) => person.roles.forEach((role) => byRole.set(role, [...(byRole.get(role) ?? []), person])));
  return byRole;
}

export function buildRoleChangeRows({ fromRoles, toRole, impact, grid }) {
  const granted = grantedByRole(grid);
  const gained = impact.gainedPermissions.length;
  const lost = impact.lostPermissions.length;
  const currentCount = fromRoles.length === 1 ? granted.get(fromRoles[0])?.size : undefined;
  const hasCurrentCount = currentCount !== undefined;
  const unchanged = gained === 0 && lost === 0;
  return [
    { key: 'role', label: 'Rol', today: staffRolesLabel(fromRoles), next: roleLabel(toRole), difference: 'Cambia' },
    {
      key: 'permissions',
      label: 'Permisos',
      today: hasCurrentCount ? pluralize(currentCount, 'permiso', 'permisos') : null,
      next: hasCurrentCount ? pluralize(currentCount - lost + gained, 'permiso', 'permisos') : null,
      difference: unchanged ? 'Sin diferencia' : `+${gained} / −${lost}`,
      unchanged,
    },
  ];
}
