import { useMyPermissions } from '@/hooks/useMyPermissions';
import { CONFIGURE_GRADE_ROUNDING_PERMISSION } from '../lib/gradeRounding';

export function useCanConfigureGradeRounding() {
  const { permissionCodes } = useMyPermissions();
  return {
    resolved: permissionCodes !== null,
    allowed: permissionCodes?.has(CONFIGURE_GRADE_ROUNDING_PERMISSION) ?? false,
  };
}
