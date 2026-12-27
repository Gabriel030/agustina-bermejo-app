import { TriangleAlert } from 'lucide-react';
import { Link } from 'react-router-dom';
import { Card } from '@/components/Card';
import { EmptyState } from '@/components/EmptyState';
import { Skeleton } from '@/components/Skeleton';
import { Button } from '@/components/ui/button';

export function CalendarSkeleton() {
  return (
    <Card className="flex flex-col gap-2 p-4" aria-busy="true" aria-label="Cargando calendario" role="group">
      <Skeleton className="h-6 w-40 motion-reduce:animate-none" />
      <div className="grid grid-cols-7 gap-1">
        {Array.from({ length: 35 }, (_, index) => (
          <Skeleton key={index} className="h-16 motion-reduce:animate-none sm:h-24" />
        ))}
      </div>
    </Card>
  );
}

export function CalendarLoadError({ onRetry }) {
  return (
    <Card className="flex flex-1 flex-col p-8" role="alert">
      <EmptyState
        icon={TriangleAlert}
        title="No pudimos cargar tu calendario"
        description="Revisá tu conexión e intentá de nuevo. Si sigue fallando, avisale a Secretaría."
        action={<Button onClick={onRetry}>Reintentar</Button>}
      />
    </Card>
  );
}

export function CalendarNoTeachingBanner() {
  return (
    <Card className="flex flex-col gap-0.5 p-4" role="status">
      <p className="font-heading text-size-15 font-semibold text-ink">No tenés comisiones activas</p>
      <p className="text-size-14 text-ink-soft">Cuando te asignen una comisión, vas a ver acá sus clases.</p>
    </Card>
  );
}

export function CalendarNoEnrollmentsBanner() {
  return (
    <Card className="flex flex-col gap-3 p-4 sm:flex-row sm:items-center sm:justify-between" role="status">
      <div className="flex flex-col gap-0.5">
        <p className="font-heading text-size-15 font-semibold text-ink">Todavía no estás inscripto a ninguna materia</p>
        <p className="text-size-14 text-ink-soft">
          Por ahora ves solo los feriados. Cuando te inscribas, vas a ver acá tus clases y mesas de examen.
        </p>
      </div>
      <Button asChild variant="outline">
        <Link to="/catalogo">Ver oferta académica</Link>
      </Button>
    </Card>
  );
}
