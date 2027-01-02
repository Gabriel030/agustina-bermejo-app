import { useEffect } from 'react';
import { useLocation } from 'react-router-dom';
import { useQueryClient } from '@tanstack/react-query';
import { readLastRole, readTabRole, resolveActiveRole } from '@/lib/activeRole';
import { myModulesQuery } from '@/hooks/useMyModules';
import { roleConfigFor } from '@/routes/roleConfig';
import { firstRealPage } from '@/routes/menuAccess';
import { preloadRolePage } from '@/routes/preloadPage';
import { appPath, rolePrefix } from '@/lib/appPaths';

export function useStartupPrefetch(usuario) {
  const queryClient = useQueryClient();
  const { pathname } = useLocation();
  const userId = usuario?.id;
  const role = resolveActiveRole({
    roles: usuario?.roles ?? [],
    urlSegment: pathname.split('/')[1],
    tabRole: readTabRole(),
    lastRole: userId == null ? null : readLastRole(userId),
  })?.toLowerCase();

  useEffect(() => {
    if (!userId || !role) return;
    queryClient.prefetchQuery(myModulesQuery);
  }, [userId, role, queryClient]);

  useEffect(() => {
    if (!userId || !role) return;
    roleConfigFor(role)?.Layout?.preload?.();
    if (pathname.startsWith(`${rolePrefix(role)}/`)) {
      preloadRolePage(role, pathname);
      return;
    }
    const pages = roleConfigFor(role)?.pages;
    const landing = pages ? firstRealPage(role, pages) : null;
    if (landing) preloadRolePage(role, appPath(role, landing));
  }, [userId, role, pathname]);
}
