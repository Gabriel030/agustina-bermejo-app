import { Link } from 'react-router-dom';
import { Card } from '@/components/Card';
import { PageContainer } from '@/components/PageContainer';
import { EmptyState } from '@/components/EmptyState';
import { Button } from '@/components/ui/button';

export function NotFound() {
  return (
    <PageContainer>
      <Card className="flex flex-1 flex-col p-12">
        <EmptyState
          title="Página no encontrada"
          description="La dirección que abriste no existe o fue movida."
          action={
            <Button asChild>
              <Link to="/">Volver al inicio</Link>
            </Button>
          }
        />
      </Card>
    </PageContainer>
  );
}
