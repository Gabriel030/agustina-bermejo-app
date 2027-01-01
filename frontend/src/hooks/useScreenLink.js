import { useActiveRole } from '@/hooks/useActiveRole';
import { useMyPermissions } from '@/hooks/useMyPermissions';
import { appPath } from '@/lib/appPaths';
import { isScreenGranted } from '@/routes/permissionGating';

export function useScreenLink() {
  const { roleBase } = useActiveRole();
  const { permissionCodes } = useMyPermissions();
  return (screen, target = screen) =>
    isScreenGranted(roleBase, screen, permissionCodes) ? appPath(roleBase, target) : null;
}
