import { RoleShell } from '@/layouts/RoleShell';
import { buildNavModel } from '@/routes/navModel';
import { menuItemsFor } from '@/routes/roleMenu';
import { useVisibleMenuItems } from '@/routes/useVisibleMenuItems';

const ITEMS = menuItemsFor('administrativo');
const APPROVALS_TO = '/administrativo/aprobaciones';

export function AdministrativoLayout() {
  const items = useVisibleMenuItems('administrativo', ITEMS);
  const approvalsTo = items.some((item) => item.to === APPROVALS_TO) ? APPROVALS_TO : undefined;
  return <RoleShell titulo="Administrativo" items={items} groups={buildNavModel('administrativo', items).groups} approvalsTo={approvalsTo} topNav="wide" />;
}
