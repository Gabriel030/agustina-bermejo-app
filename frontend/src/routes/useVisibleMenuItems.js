import { useMyModules } from '@/hooks/useMyModules';
import { useMyPermissions } from '@/hooks/useMyPermissions';
import { menuNeedsModules, visibleMenuItems } from '@/routes/menuAccess';
import { needsPermissions } from '@/routes/permissionGating';

export function useVisibleMenuItems(role, items) {
  const { permissionCodes } = useMyPermissions({ enabled: needsPermissions(role) });
  const modules = useMyModules({ enabled: menuNeedsModules(role, visibleMenuItems(role, items, { permissionCodes })) });
  return visibleMenuItems(role, items, { billingEnabled: modules.billingEnabled, crmEnabled: modules.crmEnabled, permissionCodes });
}
