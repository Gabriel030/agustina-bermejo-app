import { foreignStaffRoutesFor, roleRoutesFor, ROLE_ROUTES } from '@/routes/featureRoutes';
import { isCustomStaffRoleBase } from '@/lib/appPaths';
import { HELD_STAFF_SCREENS } from '@/routes/staffScreenHolds';

const codesOf = (route) => route.anyOf ?? (route.permission ? [route.permission] : []);

export function needsPermissions(role) {
  return isCustomStaffRoleBase(role) || roleRoutesFor(role).some((route) => !route.public);
}

export function grantingCodesOf(role, route) {
  const held = HELD_STAFF_SCREENS[role]?.[route.path] ?? [];
  return codesOf(route).filter((code) => !held.includes(code));
}

export function requiredPermissionsFor(role, slug) {
  const own = roleRoutesFor(role).find((candidate) => candidate.path === slug);
  if (own) return own.public ? [] : codesOf(own);
  const foreign = foreignStaffRoutesFor(role, slug);
  if (foreign.length === 0) return null;
  return [...new Set(foreign.flatMap((route) => grantingCodesOf(role, route)))];
}

export function isScreenGranted(role, slug, permissionCodes) {
  const required = requiredPermissionsFor(role, slug);
  if (required == null) return false;
  if (roleRoutesFor(role).find((route) => route.path === slug)?.public) return true;
  return required.some((code) => permissionCodes?.has(code));
}

export function allScreenPermissionCodes() {
  return [...new Set(ROLE_ROUTES.flatMap(codesOf))].sort();
}

export function screensGrantedBy(permissionCodes) {
  return [...new Set(ROLE_ROUTES.filter((route) => codesOf(route).some((code) => permissionCodes?.has(code))).map((route) => route.path))];
}
