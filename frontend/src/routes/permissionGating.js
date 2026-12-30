import { roleRoutesFor, ROLE_ROUTES } from '@/routes/featureRoutes';

const codesOf = (route) => route.anyOf ?? (route.permission ? [route.permission] : []);

export function needsPermissions(role) {
  return roleRoutesFor(role).some((route) => !route.public);
}

export function requiredPermissionsFor(role, slug) {
  const route = roleRoutesFor(role).find((candidate) => candidate.path === slug);
  if (!route) return null;
  return route.public ? [] : codesOf(route);
}

export function isScreenGranted(role, slug, permissionCodes) {
  const required = requiredPermissionsFor(role, slug);
  if (required == null) return false;
  if (roleRoutesFor(role).find((route) => route.path === slug).public) return true;
  return required.some((code) => permissionCodes?.has(code));
}

export function allScreenPermissionCodes() {
  return [...new Set(ROLE_ROUTES.flatMap(codesOf))].sort();
}
