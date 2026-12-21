import { useMemo } from 'react';
import { useAuth } from '@/context/AuthContext';
import { useMyPermissions } from '@/hooks/useMyPermissions';
import { useAssignableStaff } from '@/features/crm/hooks/useProspectCrm';

const MANAGE_PERMISSION = 'crm.manage_collection';
const REASSIGN_PERMISSION = 'crm.reassign_collection';

export function useCollectionAccess() {
  const { usuario } = useAuth();
  const { permissionCodes } = useMyPermissions();
  const staff = useAssignableStaff();
  const assignees = useMemo(() => {
    if (staff.data) return staff.data;
    return usuario ? [{ id: usuario.id, firstName: usuario.nombre, lastName: usuario.apellido }] : [];
  }, [staff.data, usuario]);
  return {
    assignees,
    canManage: permissionCodes?.has(MANAGE_PERMISSION) ?? false,
    canReassign: permissionCodes?.has(REASSIGN_PERMISSION) ?? false,
    currentPersonId: usuario?.id ?? null,
  };
}
