import { DIRECTOR_ROLE, GRID_ROLES, grantedByRole, moduleLabel, pluralize, roleLabel } from '@/features/permissions/lib/permissionGrid';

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

export const MODE_APPLICATION_NOTES = {
  LEGACY: 'todavía no se aplica',
  SHADOW: 'se registra, no se aplica',
  ENFORCE: 'se aplica apenas guardes',
};

export const staffFullName = (person) => `${person.apellido}, ${person.nombre}`;

export function peopleByRole(people) {
  const byRole = new Map();
  (people ?? []).forEach((person) => byRole.set(person.role, [...(byRole.get(person.role) ?? []), person]));
  return byRole;
}

export function buildRoleChangeRows({ fromRole, toRole, impact, grid }) {
  const granted = grantedByRole(grid);
  const gained = impact.gainedPermissions.length;
  const lost = impact.lostPermissions.length;
  const currentCount = granted.get(fromRole)?.size;
  const hasCurrentCount = currentCount !== undefined;
  const unchanged = gained === 0 && lost === 0;
  return [
    { key: 'role', label: 'Rol', today: roleLabel(fromRole), next: roleLabel(toRole), difference: 'Cambia' },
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

export function describeModeNotes(roleId, modules, grid, modeFor) {
  const byMode = new Map();
  modules.forEach((module) => {
    const mode = modeFor(grid, roleId, module);
    byMode.set(mode, [...(byMode.get(mode) ?? []), moduleLabel(module)]);
  });
  return [...byMode.entries()].map(([mode, labels]) => ({ mode, modules: labels, note: MODE_APPLICATION_NOTES[mode] }));
}
