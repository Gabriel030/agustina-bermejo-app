export const STAFF_ROLE_BASES = ['docente', 'preceptor', 'administrativo', 'subdirector', 'director'];

const PREFIXED_ROLE_BASES = ['alumno', 'platform_admin'];

const RENAMED_STAFF_PATHS = { '/novedades': '/gestion-de-novedades' };

export function isStaffRoleBase(roleBase) {
  return Boolean(roleBase) && !PREFIXED_ROLE_BASES.includes(roleBase);
}

export function isCustomStaffRoleBase(roleBase) {
  return isStaffRoleBase(roleBase) && !STAFF_ROLE_BASES.includes(roleBase);
}

export function rolePrefix(roleBase) {
  return PREFIXED_ROLE_BASES.includes(roleBase) ? `/${roleBase}` : '';
}

export function appPath(roleBase, slug) {
  return `${rolePrefix(roleBase)}/${slug}`;
}

export function unprefixedStaffPath(pathname, roleBase) {
  const rest = pathname.slice(roleBase.length + 1).replace(/\/+$/, '');
  if (!rest) return '/inicio';
  return RENAMED_STAFF_PATHS[rest] ?? rest;
}
