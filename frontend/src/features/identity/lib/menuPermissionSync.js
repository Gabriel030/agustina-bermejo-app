import { grantableMenuItemsFor } from '@/routes/roleMenu';
import { visibleMenuItems } from '@/routes/menuAccess';

function openMenuTargets(roleBase, items, codes) {
  const withoutMenuGate = items.map(({ to }) => ({ to }));
  return new Set(visibleMenuItems(roleBase, withoutMenuGate, { permissionCodes: codes }).map((item) => item.to));
}

export function withMenuPermissions({ role, permissions, draft, actorCodes }) {
  const roleBase = role.toLowerCase();
  const items = grantableMenuItemsFor(roleBase).filter((item) => item.menuPermission);
  const before = new Set(permissions.filter((permission) => permission.granted).map((permission) => permission.code));
  const after = new Set(permissions.filter((permission) => permission.granted !== draft.has(permission.code)).map((permission) => permission.code));
  const openBefore = openMenuTargets(roleBase, items, before);
  const openAfter = openMenuTargets(roleBase, items, after);
  const result = new Set(draft);
  const byCode = new Map(permissions.map((permission) => [permission.code, permission]));
  items.forEach(({ to, menuPermission }) => {
    const menu = byCode.get(menuPermission);
    if (!menu || draft.has(menuPermission) || openBefore.has(to) === openAfter.has(to)) return;
    if (openAfter.has(to) === after.has(menuPermission)) return;
    if (!menu.granted && !menu.extension && !actorCodes?.has(menuPermission)) return;
    result.add(menuPermission);
  });
  return result;
}
