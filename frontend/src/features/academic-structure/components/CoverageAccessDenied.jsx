import { Lock } from 'lucide-react';
import { Link } from 'react-router-dom';
import { Button } from '@/components/ui/button';
import { COVERAGE_ACCESS_DENIED_TITLE } from '@/features/academic-structure/lib/preceptorCoverage';

const DEFAULT_DESCRIPTION = 'Reasignar comisiones requiere el permiso de cobertura de preceptores. Consultá con Administración si lo necesitás.';

export function CoverageAccessDenied({ homePath, description = DEFAULT_DESCRIPTION }) {
  return (
    <div className="flex flex-col items-center gap-3 py-12 text-center">
      <span aria-hidden="true" className="flex size-14 items-center justify-center rounded-full bg-danger-bg text-danger">
        <Lock className="size-6" />
      </span>
      <h2 className="font-heading text-size-20 font-bold text-ink">{COVERAGE_ACCESS_DENIED_TITLE}</h2>
      <p className="max-w-md text-size-14 text-ink-soft">{description}</p>
      <Button asChild variant="outline">
        <Link to={homePath}>Volver al inicio</Link>
      </Button>
    </div>
  );
}
