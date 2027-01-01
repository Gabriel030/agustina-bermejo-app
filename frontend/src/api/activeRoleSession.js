import { readTabRole, roleOfSegment } from '@/lib/activeRole';

function currentRole() {
  return roleOfSegment(globalThis.location?.pathname.split('/')[1]) ?? readTabRole();
}

function claimsOf(token) {
  try {
    return JSON.parse(atob(token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/')));
  } catch {
    return null;
  }
}

export function needsRoleSwitch(token) {
  const claims = claimsOf(token);
  const role = currentRole();
  return Boolean(claims?.activeRole) && claims.activeRole !== role && Boolean(claims.roles?.includes(role));
}

export function roleToRequest(token, knownRoles) {
  const claims = claimsOf(token);
  const role = currentRole();
  if (claims?.activeRole) return claims.roles?.includes(role) ? role : claims.activeRole;
  return knownRoles.includes(role) || claims?.roles?.includes(role) ? role : null;
}
