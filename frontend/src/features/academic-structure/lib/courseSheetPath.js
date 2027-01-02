import { isCustomStaffRoleBase } from '@/lib/appPaths';
import { isScreenGranted } from '@/routes/permissionGating';

const MANAGEMENT_SCREEN = 'gestion-academica/cursos/:id';

function usesOfferSheet(roleBase, permissionCodes) {
  if (!roleBase || roleBase === 'preceptor' || roleBase === 'director') return true;
  return isCustomStaffRoleBase(roleBase) && !isScreenGranted(roleBase, MANAGEMENT_SCREEN, permissionCodes);
}

export function courseSheetPath(courseId, roleBase, permissionCodes) {
  const area = usesOfferSheet(roleBase, permissionCodes) ? 'oferta-academica' : 'gestion-academica';
  return `/${area}/cursos/${courseId}`;
}
