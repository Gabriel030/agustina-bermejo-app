import { useMyModules } from '@/hooks/useMyModules';
import { useMyPermissions } from '@/hooks/useMyPermissions';
import { menuNeedsModules, visibleMenuItems } from '@/routes/menuAccess';
import { needsPermissions } from '@/routes/permissionGating';

export function useVisibleMenuItems(role, items) {
  const modules = useMyModules({ enabled: menuNeedsModules(role, items) });
  const { permissionCodes } = useMyPermissions({ enabled: needsPermissions(role) });
  return visibleMenuItems(role, items, { billingEnabled: modules.billingEnabled, crmEnabled: modules.crmEnabled, permissionCodes });
}
