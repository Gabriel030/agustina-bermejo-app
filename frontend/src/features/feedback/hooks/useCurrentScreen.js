import { useMemo } from 'react';
import { useLocation } from 'react-router-dom';
import { readTabRole } from '@/lib/activeRole';
import { PUBLIC_ROUTES, ROLE_ROUTES, SHARED_ROUTES } from '@/routes/featureRoutes';
import { pageLabels } from '@/routes/roleMenu';
import { buildScreenRegistry, detectScreen } from '@/routes/screenRegistry';

export function useCurrentScreen() {
  const { pathname } = useLocation();
  const registry = useMemo(
    () => buildScreenRegistry({ publicRoutes: PUBLIC_ROUTES, sharedRoutes: SHARED_ROUTES, roleRoutes: ROLE_ROUTES, labels: pageLabels() }),
    [],
  );
  const roleBase = readTabRole()?.toLowerCase();
  return detectScreen(pathname, registry.filter((entry) => !roleBase || !entry.roleBase || entry.roleBase === roleBase));
}
