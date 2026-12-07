import { Link } from 'react-router-dom';
import { EmptyState } from '@/components/EmptyState';
import { Button } from '@/components/ui/button';
import { COVERAGE_ACCESS_DENIED_TITLE } from '@/features/academic-structure/lib/preceptorCoverage';

export function CoverageAccessDenied({ homePath }) {
  return (
    <div role="alert">
      <EmptyState
        icon="🔒"
        title={COVERAGE_ACCESS_DENIED_TITLE}
        description="Consultá con Administración si necesitás acceso."
        action={
          <Button asChild variant="outline">
            <Link to={homePath}>Ir a Inicio</Link>
          </Button>
        }
      />
    </div>
  );
}
