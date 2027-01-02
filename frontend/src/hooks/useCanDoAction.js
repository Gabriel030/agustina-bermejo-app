import { useActiveRole } from '@/hooks/useActiveRole';
import { useMyPermissions } from '@/hooks/useMyPermissions';
import { canDoAction } from '@/lib/actionAccess';

export function useCanDoAction(action) {
  const { roleBase } = useActiveRole();
  const { permissionCodes } = useMyPermissions();
  return canDoAction(action, roleBase, permissionCodes);
}
