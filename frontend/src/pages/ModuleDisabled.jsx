import { appPath } from '@/lib/appPaths';
import { Lock } from 'lucide-react';
import { Link } from "react-router-dom";
import { PageContainer } from "@/components/PageContainer";
import { Card } from "@/components/Card";
import { EmptyState } from "@/components/EmptyState";
import { Button } from "@/components/ui/button";

export function ModuleDisabled({ role }) {
  return (
    <PageContainer>
      <Card className="flex flex-1 flex-col p-12">
        <EmptyState
          icon={Lock}
          title="Este módulo no está habilitado en tu instituto"
          description="Si lo necesitás, consultalo con quien administra tu instituto."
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
