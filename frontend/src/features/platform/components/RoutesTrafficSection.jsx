import { useState } from 'react';
import { Card } from '@/components/Card';
import { ChoiceChip } from '@/components/ChoiceChip';
import { EmptyState } from '@/components/EmptyState';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Skeleton } from '@/components/Skeleton';
import { DataTable } from '@/components/table/DataTable';
import { ROUTE_COLUMNS } from '@/features/platform/components/routeColumns';
import { useInstanceRoutes } from '@/features/platform/hooks/useInstanceRoutes';
import { routesCoverageText } from '@/features/platform/lib/metricsView';

const SORTS = [
  { id: 'p95', label: 'Más lentas' },
  { id: 'errors', label: 'Más errores' },
  { id: 'count', label: 'Más tráfico' },
];

function RoutesBody({ query, timeWindow }) {
  if (query.isLoading) {
    return (
      <div role="status" aria-label="Cargando las rutas">
        <Skeleton className="h-48 w-full" />
      </div>
    );
  }
  if (query.isError) return <LoadErrorState bare error={query.error} onRetry={query.refetch} resource="las rutas" />;
  const coverage = routesCoverageText(query.data.from, timeWindow.from);
  return (
    <>
      {coverage && <p className="text-size-13 text-ink-soft">{coverage}</p>}
      <DataTable
        compact
        columns={ROUTE_COLUMNS}
        data={query.data.routes}
        getRowId={(route) => `${route.method} ${route.route}`}
        caption="Rutas del rango elegido"
        emptyState={<EmptyState title="Sin rutas en este rango" description="La instancia no reportó tráfico entre estas fechas." />}
        minWidth={520}
      />
    </>
  );
}

export function RoutesTrafficSection({ instituteId, timeWindow }) {
  const [sort, setSort] = useState('p95');
  const query = useInstanceRoutes(instituteId, timeWindow, sort);

  return (
    <Card as="section" aria-label="Rutas" className="flex flex-col gap-3 p-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h3 className="font-heading text-size-15 font-semibold text-ink">Rutas</h3>
          <p className="text-size-12 text-ink-soft">Normalizadas, sin ids. El resto se agrupa en «(otras)».</p>
        </div>
        <div role="group" aria-label="Ordenar rutas" className="flex flex-wrap gap-2">
          {SORTS.map(({ id, label }) => (
            <ChoiceChip key={id} size="md" selected={id === sort} onClick={() => setSort(id)} className="pointer-coarse:min-h-11">
              {label}
            </ChoiceChip>
          ))}
        </div>
      </div>
      <RoutesBody query={query} timeWindow={timeWindow} />
    </Card>
  );
}
