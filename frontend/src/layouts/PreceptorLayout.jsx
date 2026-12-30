import { RoleShell } from '@/layouts/RoleShell';
import { buildNavModel } from '@/routes/navModel';
import { menuItemsFor } from '@/routes/roleMenu';
import { useVisibleMenuItems } from '@/routes/useVisibleMenuItems';

const ITEMS = menuItemsFor('preceptor');

export function PreceptorLayout() {
  const items = useVisibleMenuItems('preceptor', ITEMS);
  return <RoleShell titulo="Preceptor" items={items} groups={buildNavModel('preceptor', items).groups} topNav="wide" />;
}
