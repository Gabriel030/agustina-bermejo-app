import { createElement } from 'react';
import { Navigate, useLocation } from 'react-router-dom';
import { useAuth } from '@/context/AuthContext';
import { useActiveRole } from '@/hooks/useActiveRole';
import { readLastRole, readTabRole, writeTabRole } from '@/lib/activeRole';
import { STAFF_ROLE_BASES, unprefixedStaffPath } from '@/lib/appPaths';
import { RoleRemovedRedirect } from '@/routes/ProtectedRoute';
import { ROLE_CONFIG } from '@/routes/roleConfig';

export function LegacyStaffRedirect({ roleBase }) {
  const { pathname, search, hash, state } = useLocation();
  const { roles } = useAuth();
  const role = roleBase.toUpperCase();
  if (roles.includes(role)) writeTabRole(role);
  return <Navigate to={`${unprefixedStaffPath(pathname, roleBase)}${search}${hash}`} replace state={state} />;
}

export function StaffShell() {
  const { usuario, roles, loggedOut, sessionExpired } = useAuth();
  const { roleBase } = useActiveRole();
  const location = useLocation();

  if (!usuario) {
    return <Navigate to="/login" replace state={loggedOut ? undefined : { from: location, expired: sessionExpired }} />;
  }

  const tabRole = readTabRole();
  if (tabRole && roles.length && !roles.includes(tabRole) && readLastRole(usuario.id) === tabRole) {
    return <RoleRemovedRedirect userId={usuario.id} removedRole={tabRole} roles={roles} />;
  }

  if (!STAFF_ROLE_BASES.includes(roleBase)) return <Navigate to="/no-autorizado" replace />;

  return createElement(ROLE_CONFIG[roleBase].Layout);
}
