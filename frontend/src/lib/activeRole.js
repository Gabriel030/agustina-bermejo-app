export const PLATFORM_ROLE = 'PLATFORM_ADMIN';

export const ROLE_ORDER = ['DIRECTOR', 'SUBDIRECTOR', 'ADMINISTRATIVO', 'PRECEPTOR', 'DOCENTE', 'ALUMNO'];

export const ROLE_LABELS = {
  DIRECTOR: 'ADMIN',
  SUBDIRECTOR: 'Subdirector',
  ADMINISTRATIVO: 'Administrativo',
  PRECEPTOR: 'Preceptor',
  DOCENTE: 'Docente',
  ALUMNO: 'Alumno',
  PLATFORM_ADMIN: 'Plataforma',
};

export function isCustomRole(role) {
  return !ROLE_ORDER.includes(role) && role !== PLATFORM_ROLE;
}

const catalogLabels = new Map();

export function registerRoleLabels(roles) {
  roles?.forEach(({ code, label }) => catalogLabels.set(code, label));
}

function orderIndex(role) {
  const index = ROLE_ORDER.indexOf(role);
  return index < 0 ? ROLE_ORDER.length - 1.5 : index;
}

export function roleLabel(role) {
  return ROLE_LABELS[role] ?? catalogLabels.get(role) ?? role;
}

export function sortRoles(roles) {
  return [...roles].sort((a, b) => orderIndex(a) - orderIndex(b));
}

export function selectableRoles(roles = []) {
  const instituteRoles = roles.filter((role) => role !== PLATFORM_ROLE);
  return sortRoles(instituteRoles.length ? instituteRoles : roles);
}

export function roleOfSegment(segment) {
  const role = segment?.toUpperCase();
  return ROLE_ORDER.includes(role) || role === PLATFORM_ROLE ? role : null;
}

export function resolveActiveRole({ roles = [], urlSegment, tabRole, lastRole }) {
  const fromUrl = roleOfSegment(urlSegment);
  if (fromUrl && roles.includes(fromUrl)) return fromUrl;
  if (tabRole && roles.includes(tabRole)) return tabRole;
  if (lastRole && roles.includes(lastRole)) return lastRole;
  return selectableRoles(roles)[0] ?? null;
}

const lastRoleKey = (userId) => `activeRole.last.${userId}`;
const askAlwaysKey = (userId) => `activeRole.askAlways.${userId}`;

function safeGet(key) {
  try {
    return localStorage.getItem(key);
  } catch {
    return null;
  }
}

function safeSet(key, value) {
  try {
    localStorage.setItem(key, value);
  } catch {
    return;
  }
}

function safeRemove(key) {
  try {
    localStorage.removeItem(key);
  } catch {
    return;
  }
}

export function readLastRole(userId) {
  return safeGet(lastRoleKey(userId));
}

export function writeLastRole(userId, role) {
  safeSet(lastRoleKey(userId), role);
}

export function clearLastRole(userId) {
  safeRemove(lastRoleKey(userId));
}

const TAB_ROLE_KEY = 'activeRole.tab';

export function readTabRole() {
  try {
    return sessionStorage.getItem(TAB_ROLE_KEY);
  } catch {
    return null;
  }
}

export function writeTabRole(role) {
  try {
    sessionStorage.setItem(TAB_ROLE_KEY, role);
  } catch {
    return;
  }
}

export function readAskAlways(userId) {
  return safeGet(askAlwaysKey(userId)) === 'true';
}

export function writeAskAlways(userId, value) {
  if (value) safeSet(askAlwaysKey(userId), 'true');
  else safeRemove(askAlwaysKey(userId));
}

export function rolePath(role) {
  return `/${role.toLowerCase()}/inicio`;
}

export function homePathFor(usuario) {
  if (!usuario?.roles?.length) return '/catalogo';
  const role = resolveActiveRole({ roles: usuario.roles, lastRole: readLastRole(usuario.id) });
  return rolePath(role);
}

export function postLoginPathFor(usuario) {
  if (!usuario?.roles?.length) return '/catalogo';
  const choices = selectableRoles(usuario.roles);
  const lastRole = readLastRole(usuario.id);
  const mustChoose = choices.length > 1 && (readAskAlways(usuario.id) || !choices.includes(lastRole));
  return mustChoose ? '/elegir-rol' : homePathFor(usuario);
}
