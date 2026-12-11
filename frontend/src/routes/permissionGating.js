import screenPermissions from '@/routes/screenPermissions.json';

export const PERMISSION_FILTERED_ROLES = ['docente', 'preceptor', 'administrativo', 'subdirector', 'director'];

export function followsPermissionGrid(role) {
  return PERMISSION_FILTERED_ROLES.includes(role);
}

export function requiredPermissionsFor(role, slug) {
  const entry = screenPermissions.screens[slug];
  if (!entry) return null;
  return entry.byRole?.[role] ?? entry.codes ?? null;
}

export function isScreenGranted(role, slug, permissionCodes) {
  if (permissionCodes == null || !followsPermissionGrid(role)) return true;
  const required = requiredPermissionsFor(role, slug);
  if (!required || required.length === 0) return true;
  return required.some((code) => permissionCodes.has(code));
}

export function allScreenPermissionCodes() {
  const codes = Object.values(screenPermissions.screens).flatMap((entry) => [
    ...(entry.codes ?? []),
    ...Object.values(entry.byRole ?? {}).flat(),
  ]);
  return [...new Set(codes)].sort();
}
