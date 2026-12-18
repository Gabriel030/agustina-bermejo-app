import { useState } from 'react';
import { EmptyState } from '@/components/EmptyState';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Paginador } from '@/components/Paginador';
import { StatusPill } from '@/components/StatusPill';
import { Card } from '@/components/Card';
import { Skeleton } from '@/components/Skeleton';
import { DataTable } from '@/components/table/DataTable';
import { useInstituteFeatureChanges } from '@/features/platform/hooks/useInstituteFeatureChanges';
import { CHANGE_STATUS, moduleLabel } from '@/features/platform/lib/instituteView';
import { formatDateTime } from '@/lib/billing';

const HISTORY_COLUMNS = [
  { id: 'requestedAt', header: 'Fecha', accessorFn: (change) => change.requestedAt, meta: { cardTitle: true }, cell: ({ row }) => <span className="tabular-nums">{formatDateTime(row.original.requestedAt)}</span> },
  { id: 'code', header: 'Módulo', accessorFn: (change) => moduleLabel(change.code), meta: { cardBlock: true } },
  { id: 'enabled', header: 'Cambio', accessorFn: (change) => (change.enabled ? 'Activar' : 'Apagar'), meta: { cardBlock: true } },
  { id: 'requestedBy', header: 'Quién', accessorFn: (change) => change.requestedBy?.fullName ?? 'Sin dato', meta: { cardBlock: true } },
  { id: 'reason', header: 'Motivo', accessorFn: (change) => change.reason, meta: { cardBlock: true }, cell: ({ row }) => <span className="whitespace-normal">{row.original.reason}</span> },
  {
    id: 'status',
    header: 'Resultado',
    accessorFn: (change) => (CHANGE_STATUS[change.status] ?? CHANGE_STATUS.PENDING).label,
    meta: { cardBlock: true },
    cell: ({ row }) => {
      const status = CHANGE_STATUS[row.original.status] ?? CHANGE_STATUS.PENDING;
      return <StatusPill tone={status.tone}>{status.label}</StatusPill>;
    },
  },
];

export function InstituteHistoryTab({ instituteId }) {
  const [page, setPage] = useState(0);
  const query = useInstituteFeatureChanges(instituteId, page);

  if (query.isLoading) return <Skeleton className="h-40 w-full" aria-label="Cargando historial" />;
  if (query.isError) return <LoadErrorState error={query.error} onRetry={query.refetch} resource="el historial" />;
  const changes = query.data?.content ?? [];
  if (changes.length === 0) {
    return (
      <Card className="p-12">
        <EmptyState title="Todavía no hay cambios" description="Cuando pidas prender o apagar un módulo, queda registrado acá." />
      </Card>
    );
  }

  return (
    <div className="flex flex-col gap-3">
      <DataTable
        compact
        columns={HISTORY_COLUMNS}
        data={changes}
        getRowId={(change) => String(change.id)}
        caption="Historial de cambios"
        emptyState={<EmptyState title="Todavía no hay cambios" description="Cuando pidas prender o apagar un módulo, queda registrado acá." />}
        minWidth={760}
      />
      <Paginador page={page} totalPages={query.data.totalPages} onChange={setPage} total={query.data.totalElements} pageSize={query.data.size} busy={query.isFetching} alwaysShowRange />
    </div>
  );
}
