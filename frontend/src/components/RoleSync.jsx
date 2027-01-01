import { useContext, useEffect } from 'react';
import { QueryClientContext } from '@tanstack/react-query';
import { useLocation } from 'react-router-dom';
import { toast } from '@/components/ui/toast-store';
import { useAuth } from '@/context/AuthContext';
import {
  readLastRole,
  readTabRole,
  resolveActiveRole,
  roleLabel,
  roleOfSegment,
  selectableRoles,
  writeLastRole,
  writeTabRole,
} from '@/lib/activeRole';

export function RoleSync() {
  const { usuario } = useAuth();
  const { pathname } = useLocation();
  const queryClient = useContext(QueryClientContext);
  const userId = usuario?.id;
  const roles = usuario?.roles;
  const [, first, second] = pathname.split('/');
  const segment = second === 'inicio' ? first?.toUpperCase() : roleOfSegment(first);

  useEffect(() => {
    if (userId == null || !roles) return;
    if (!segment || !roles.includes(segment)) {
      const pinned = resolveActiveRole({ roles, tabRole: readTabRole(), lastRole: readLastRole(userId) });
      if (pinned) writeTabRole(pinned);
      return;
    }
    writeTabRole(segment);
    const lastRole = readLastRole(userId);
    if (lastRole === segment) return;
    writeLastRole(userId, segment);
    if (lastRole && roles.includes(lastRole) && selectableRoles(roles).length > 1) {
      queryClient?.invalidateQueries();
      toast(`Ahora estás como ${roleLabel(segment)}`);
    }
  }, [userId, roles, segment, queryClient]);

  return null;
}
