import { Lock } from 'lucide-react';
import { Link } from 'react-router-dom';
import { PageContainer } from '@/components/PageContainer';
import { Card } from '@/components/Card';
import { EmptyState } from '@/components/EmptyState';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Button } from '@/components/ui/button';
import { CargaInicial } from '@/pages/CargaInicial';
import { appPath } from '@/lib/appPaths';
import { useMyPermissions } from '@/hooks/useMyPermissions';
import { isScreenGranted, needsPermissions } from '@/routes/permissionGating';

export function PermissionGate({ role, path, children }) {
  const { permissionCodes, isLoading, isError, refetch } = useMyPermissions({ enabled: needsPermissions(role) });
  if (isScreenGranted(role, path, permissionCodes)) return children;
  if (permissionCodes == null && isLoading) return <CargaInicial />;
  if (permissionCodes == null && isError) {
    return (
      <PageContainer>
        <LoadErrorState resource="tus permisos" onRetry={refetch} />
      </PageContainer>
    );
  }
  return (
    <PageContainer>
      <Card className="flex flex-1 flex-col p-12">
        <EmptyState
          icon={Lock}
          title="No tenés acceso a esta pantalla"
          description="Tu rol no tiene permiso para usarla. Si lo necesitás, pedíselo a Dirección."
          action={
            <Button asChild variant="outline">
              <Link to={appPath(role, 'inicio')}>Volver a Inicio</Link>
            </Button>
          }
        />
      </Card>
    </PageContainer>
  );
}
