import { useMyPermissions } from '@/hooks/useMyPermissions';

export const CORRECT_LOCKED_PLAN_PERMISSION = 'academicstructure.correct_locked_plan';

export function useCanCorrectLockedPlan() {
  const { permissionCodes } = useMyPermissions();
  return permissionCodes?.has(CORRECT_LOCKED_PLAN_PERMISSION) ?? false;
}
