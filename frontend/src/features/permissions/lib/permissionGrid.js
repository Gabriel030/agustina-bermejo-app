export const MAX_CHANGES_PER_CALL = 200;
export const MIN_REASON_LENGTH = 10;
export const MAX_REASON_LENGTH = 500;

export const DIRECTOR_ROLE = 'DIRECTOR';

export const GRID_ROLES = [
  { id: 'DIRECTOR', label: 'ADMIN' },
  { id: 'SUBDIRECTOR', label: 'Subdirector' },
  { id: 'ADMINISTRATIVO', label: 'Administrativo' },
  { id: 'PRECEPTOR', label: 'Preceptor' },
  { id: 'DOCENTE', label: 'Docente' },
];

export const SENSITIVE_TOOLTIP = 'Permiso sensible: requiere confirmación reforzada';
export const GRID_FORBIDDEN_CODE = 'PERMISSION_GRID_FORBIDDEN';

export function rolesPresentIn(grid) {
  const present = new Set(grid.roles.map((entry) => entry.role));
  return GRID_ROLES.filter((role) => present.has(role.id));
}

const MODULE_LABELS = {
  announcement: 'Avisos',
  billing: 'Facturación y cobranza',
  catalog: 'Catálogo de precios',
  chat: 'Mensajes',
  academicstructure: 'Estructura académica',
  enrollment: 'Inscripciones',
  attendance: 'Asistencia',
  evaluation: 'Evaluación',
  graduation: 'Egreso',
  identity: 'Personas y accesos',
  notification: 'Notificaciones',
  dataimport: 'Importación de datos',
  audit: 'Auditoría',
  certificate: 'Certificados de egreso',
  platform: 'Configuración del instituto',
  analytics: 'Analítica',
  document: 'Documentos',
  news: 'Novedades',
  informative_session: 'Reuniones informativas',
  crm: 'Comercial',
  reports: 'Reportes',
  onboarding: 'Primeros pasos',
  menu: 'Menú',
  notice: 'Recepción de avisos',
  organization: 'Organigrama',
  website: 'Web propia',
};

export function moduleLabel(module) {
  if (MODULE_LABELS[module]) return MODULE_LABELS[module];
  const spaced = module.replace(/[._-]+/g, ' ');
  return spaced.charAt(0).toUpperCase() + spaced.slice(1);
}

export const roleLabel = (roleId) => GRID_ROLES.find((role) => role.id === roleId)?.label ?? roleId;

export const changeKey = (role, code) => `${role}|${code}`;

export function grantedByRole(grid) {
  const byRole = new Map();
  grid.roles.forEach(({ role, permissionCodes }) => byRole.set(role, new Set(permissionCodes)));
  return byRole;
}

export function permissionMatches(module, permission, query) {
  const needle = query.trim().toLowerCase();
  if (!needle) return true;
  return [permission.description, permission.code, moduleLabel(module.module)].some((text) => text.toLowerCase().includes(needle));
}

export const ROLE_FILTER_OPTIONS = [
  { value: 'granted', label: 'Con el permiso' },
  { value: 'denied', label: 'Sin el permiso' },
];

export function matchesRoleFilters(permission, roleFilters, grantedRoles) {
  return Object.entries(roleFilters).every(([roleId, selected]) => {
    if (!selected?.length) return true;
    const state = grantedRoles.get(roleId)?.has(permission.code) ? 'granted' : 'denied';
    return selected.includes(state);
  });
}

export function chunkChanges(changes, size = MAX_CHANGES_PER_CALL) {
  const chunks = [];
  for (let start = 0; start < changes.length; start += size) chunks.push(changes.slice(start, start + size));
  return chunks;
}

export function pluralize(count, singular, plural) {
  return `${count} ${count === 1 ? singular : plural}`;
}

export function describeChangeCount(count) {
  return `${count} ${count === 1 ? 'cambio' : 'cambios'}`;
}
