import { useMyPermissions } from '@/hooks/useMyPermissions';

export function useCan(code) {
  const { permissionCodes } = useMyPermissions();
  return permissionCodes?.has(code) ?? false;
}
