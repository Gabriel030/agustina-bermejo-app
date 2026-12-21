import { RoleShell } from '@/layouts/RoleShell';
import { buildNavModel } from '@/routes/navModel';
import { menuItemsFor } from '@/routes/roleMenu';
import { useVisibleMenuItems } from '@/routes/useVisibleMenuItems';

const ITEMS = menuItemsFor('subdirector');
const APPROVALS_TO = '/subdirector/aprobaciones';

export function SubdirectorLayout() {
  const items = useVisibleMenuItems('subdirector', ITEMS);
  const approvalsTo = items.some((item) => item.to === APPROVALS_TO) ? APPROVALS_TO : undefined;
  return <RoleShell titulo="Subdirector" items={items} groups={buildNavModel('subdirector', items).groups} approvalsTo={approvalsTo} topNav="wide" />;
}
