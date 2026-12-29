import { RoleShell } from '@/layouts/RoleShell';
import { menuItemsFor } from '@/routes/roleMenu';
import { useVisibleMenuItems } from '@/routes/useVisibleMenuItems';

const ITEMS = menuItemsFor('docente');

export function DocenteLayout() {
  const items = useVisibleMenuItems('docente', ITEMS);
  return <RoleShell titulo="Docente" items={items} topNav />;
}
