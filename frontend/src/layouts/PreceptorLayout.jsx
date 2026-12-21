import { RoleShell } from '@/layouts/RoleShell';
import { useMyModules } from '@/hooks/useMyModules';
import { buildNavModel } from '@/routes/navModel';
import { menuItemsFor } from '@/routes/roleMenu';
import { menuNeedsModules, visibleMenuItems } from '@/routes/menuAccess';

const ITEMS = menuItemsFor('preceptor');

export function PreceptorLayout() {
  const modules = useMyModules({ enabled: menuNeedsModules('preceptor', ITEMS) });
  const items = visibleMenuItems('preceptor', ITEMS, { crmEnabled: modules.crmEnabled });
  return <RoleShell titulo="Preceptor" items={items} groups={buildNavModel('preceptor', items).groups} topNav="wide" />;
}
