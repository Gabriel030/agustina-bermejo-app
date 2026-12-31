import effective from '../../../backend/src/test/resources/security/role-effective-permissions.json';
import { menuItemsFor } from '@/routes/roleMenu';
import { visibleMenuItems } from '@/routes/menuAccess';

export function effectiveMenuItems(role) {
  const codes = effective[role.toUpperCase()];
  return visibleMenuItems(role, menuItemsFor(role), { permissionCodes: codes ? new Set(codes) : null });
}
