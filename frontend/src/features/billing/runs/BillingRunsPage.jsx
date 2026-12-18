import { useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { PageContainer } from '@/components/PageContainer';
import { Card } from '@/components/Card';
import { Buscador } from '@/components/Buscador';
import { EmptyState } from '@/components/EmptyState';
import { InfoTip } from '@/components/InfoTip';
import { KpiFilterChip } from '@/components/KpiFilterChip';
import { KpiSegmentedGroup } from '@/components/KpiSegmentedGroup';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Skeleton } from '@/components/Skeleton';
import { DataTable } from '@/components/table/DataTable';
import { useNightlyRuns } from '@/features/billing/hooks/useNightlyRuns';
import { BILLING_RUN_COLUMNS } from './billingRunColumns';
import { RUN_FILTERS, countRunsByFilter, matchesRunFilter, searchRunsByDate } from './runFilters';

const SCHEDULE_HINT = 'Corre todos los días a las 03:00: vencimientos, recargos, estado de pago e imputación del saldo a favor. Lo que falla se reprocesa la noche siguiente.';

const HEADER = {
  title: 'Corridas de facturación',
  description: 'Qué hizo el sistema cada noche con vencimientos, bloqueos, recordatorios y pagos.',
  titleHelp: <InfoTip label="Cómo funciona el proceso nocturno">{SCHEDULE_HINT}</InfoTip>,
};

export function BillingRunsPage() {
  const navigate = useNavigate();
  const runs = useNightlyRuns();
  const [filter, setFilter] = useState('all');
  const [query, setQuery] = useState('');
  const list = useMemo(() => runs.data ?? [], [runs.data]);
  const counts = useMemo(() => countRunsByFilter(list), [list]);
  const visibleRuns = useMemo(() => searchRunsByDate(list.filter((run) => matchesRunFilter(run, filter)), query), [list, filter, query]);

  if (runs.isLoading) {
    return (
      <PageContainer {...HEADER}>
        <div className="flex flex-col gap-4" aria-busy="true">
          <Skeleton className="h-10 w-96" />
          <Skeleton className="h-64 w-full" />
        </div>
      </PageContainer>
    );
  }

  if (runs.isError) {
    return (
      <PageContainer {...HEADER}>
        <LoadErrorState error={runs.error} resource="las corridas de facturación" onRetry={runs.refetch} />
      </PageContainer>
    );
  }

  if (list.length === 0) {
    return (
      <PageContainer {...HEADER}>
        <Card>
          <EmptyState title="Todavía no hay corridas registradas" description="Cuando corra el proceso de las 03:00 va a aparecer acá." />
        </Card>
      </PageContainer>
    );
  }

  return (
    <PageContainer {...HEADER}>
      <KpiSegmentedGroup label="Filtrar corridas por estado">
        {RUN_FILTERS.map((option) => (
          <KpiFilterChip
            key={option.value}
            variant="segmented"
            label={option.label}
            count={counts[option.value]}
            pressed={filter === option.value}
            onClick={() => setFilter(option.value)}
          />
        ))}
      </KpiSegmentedGroup>
      <Buscador value={query} onChange={setQuery} placeholder="Buscar por fecha" ariaLabel="Buscar por fecha" />
      <Card className="p-0">
        <DataTable
          columns={BILLING_RUN_COLUMNS}
          data={visibleRuns}
          getRowId={(run) => String(run.id)}
          initialSorting={[{ id: 'startedAt', desc: true }]}
          onRowClick={(run) => navigate(String(run.id))}
          emptyState={<EmptyState variant="filtered" title="Ninguna corrida coincide con la búsqueda." description="Probá con otra fecha o cambiá el estado." />}
          minWidth={880}
        />
      </Card>
    </PageContainer>
  );
}
