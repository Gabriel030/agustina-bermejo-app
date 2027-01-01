import { RoleShell } from '@/layouts/RoleShell';
import { roleLabel } from '@/lib/activeRole';
import { buildNavModel } from '@/routes/navModel';
import { grantableMenuItemsFor } from '@/routes/roleMenu';
import { useVisibleMenuItems } from '@/routes/useVisibleMenuItems';

const APPROVALS_TO = '/aprobaciones';

const TOP_NAV = { director: 'wideDirector', subdirector: 'wide', administrativo: 'wide', preceptor: 'wide' };

export function StaffLayout({ role }) {
  const items = useVisibleMenuItems(role, grantableMenuItemsFor(role));
  const approvalsTo = items.some((item) => item.to === APPROVALS_TO) ? APPROVALS_TO : undefined;
  return <RoleShell titulo={roleLabel(role.toUpperCase())} items={items} groups={buildNavModel(role, items).groups} approvalsTo={approvalsTo} topNav={TOP_NAV[role] ?? true} />;
}
