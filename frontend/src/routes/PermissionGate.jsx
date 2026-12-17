import { Lock } from 'lucide-react';
import { Link } from 'react-router-dom';
import { PageContainer } from '@/components/PageContainer';
import { Card } from '@/components/Card';
import { EmptyState } from '@/components/EmptyState';
import { Button } from '@/components/ui/button';
import { useMyPermissions } from '@/hooks/useMyPermissions';
import { followsPermissionGrid, isScreenGranted } from '@/routes/permissionGating';

export function PermissionGate({ role, path, children }) {
  const { permissionCodes } = useMyPermissions({ enabled: followsPermissionGrid(role) });
  if (isScreenGranted(role, path, permissionCodes)) return children;
  return (
    <PageContainer>
      <Card className="flex flex-1 flex-col p-12">
        <EmptyState
          icon={Lock}
          title="No tenés acceso a esta pantalla"
          description="Tu rol no tiene permiso para usarla. Si lo necesitás, pedíselo a Dirección."
          action={
            <Button asChild variant="outline">
              <Link to={`/${role}/inicio`}>Volver a Inicio</Link>
            </Button>
          }
        />
      </Card>
    </PageContainer>
  );
}
