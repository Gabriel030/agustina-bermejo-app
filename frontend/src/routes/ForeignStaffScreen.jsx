import { Navigate } from 'react-router-dom';
import { useMyPermissions } from '@/hooks/useMyPermissions';
import { foreignStaffRoutesFor } from '@/routes/featureRoutes';
import { ModuleGate } from '@/routes/ModuleGate';
import { PermissionGate } from '@/routes/PermissionGate';
import { grantingCodesOf, isScreenGranted } from '@/routes/permissionGating';

export function ForeignStaffScreen({ role, path }) {
  const { permissionCodes } = useMyPermissions();
  if (permissionCodes != null && !isScreenGranted(role, path, permissionCodes)) return <Navigate to="/no-autorizado" replace />;
  const route = foreignStaffRoutesFor(role, path).find((candidate) => grantingCodesOf(role, candidate).some((code) => permissionCodes?.has(code)));
  return (
    <PermissionGate role={role} path={path}>
      <ModuleGate role={role} path={path}>{route?.element}</ModuleGate>
    </PermissionGate>
  );
}
