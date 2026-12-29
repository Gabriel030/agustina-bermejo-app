function urlRole() {
  const segment = globalThis.location?.pathname.split('/')[1];
  return segment ? segment.toUpperCase() : null;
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
  const role = urlRole();
  return Boolean(claims?.activeRole) && claims.activeRole !== role && Boolean(claims.roles?.includes(role));
}

export function roleToRequest(token, knownRoles) {
  const claims = claimsOf(token);
  const role = urlRole();
  if (claims?.activeRole) return claims.roles?.includes(role) ? role : claims.activeRole;
  return knownRoles.includes(role) ? role : null;
}
