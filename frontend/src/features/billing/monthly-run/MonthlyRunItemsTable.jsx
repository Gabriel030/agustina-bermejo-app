import { useMemo, useState } from 'react';
import { Inbox, RotateCw } from 'lucide-react';
import { toast } from '@/components/ui/toast-store';
import { Buscador } from '@/components/Buscador';
import { EmptyState } from '@/components/EmptyState';
import { KpiFilterChip } from '@/components/KpiFilterChip';
import { KpiSegmentedGroup } from '@/components/KpiSegmentedGroup';
import { Notice } from '@/components/Notice';
import { StatusPill } from '@/components/StatusPill';
import { DataTable } from '@/components/table/DataTable';
import { Button } from '@/components/ui/button';
import { FEE_TYPE_LABELS, formatDateTime } from '@/lib/billing';
import { formatMoneyTrimmed } from '@/lib/utils';
import { STANDARD_PAGE_SIZE } from '@/lib/pagination';
import { useMonthlyRunItems, useRetryMonthlyRunItem } from '@/features/billing/hooks/useMonthlyRuns';
import { ITEM_SEGMENTS, ITEM_STATE_LABELS, ITEM_STATE_TONES, isRetryableResult, matchesStudentQuery, segmentCounts } from './monthlyRunLabels';

const SEARCH_PAGE_SIZE = 200;

function studentLabel(item) {
  return item.studentName ?? `Inscripción #${item.enrollmentId}`;
}

function conceptLabel(item) {
  return item.feeType ? (FEE_TYPE_LABELS[item.feeType] ?? item.feeType) : '—';
}

function ItemDetail({ item, monthlyRunId }) {
  const retryItem = useRetryMonthlyRunItem();
  const handleRetry = () =>
    retryItem.mutate(
      { monthlyRunId, itemId: item.id },
      {
        onSuccess: (retried) =>
          retried && isRetryableResult(retried.result) ? toast.error(`${studentLabel(item)} sigue fallando`) : toast.success(`${studentLabel(item)} reintentada`),
        onError: (error) => toast.error(error.message),
      },
    );
  return (
    <div className="flex flex-col gap-3 p-4">
      <dl className="grid grid-cols-1 gap-x-6 gap-y-2 text-sm sm:grid-cols-2">
        <div>
          <dt className="text-xs font-bold uppercase text-ink-faint">Motivo</dt>
          <dd className="text-ink">{item.message || 'Sin detalle'}</dd>
        </div>
        <div>
          <dt className="text-xs font-bold uppercase text-ink-faint">Código</dt>
          <dd className="text-ink">{item.errorCode || item.decisionCode || '—'}</dd>
        </div>
        <div>
          <dt className="text-xs font-bold uppercase text-ink-faint">Intentos</dt>
          <dd className="tabular-nums text-ink">{item.attempts ?? 0}</dd>
        </div>
        <div>
          <dt className="text-xs font-bold uppercase text-ink-faint">Próximo reintento</dt>
          <dd className="text-ink">{item.nextRetryAt ? formatDateTime(item.nextRetryAt) : '—'}</dd>
        </div>
      </dl>
      {isRetryableResult(item.result) && (
        <div>
          <Button type="button" variant="outline" size="sm" loading={retryItem.isPending} onClick={handleRetry}>
            <RotateCw aria-hidden="true" /> Reintentar ahora
          </Button>
        </div>
      )}
    </div>
  );
}

export function MonthlyRunItemsTable({ monthlyRunId, counters }) {
  const [page, setPage] = useState(1);
  const [segment, setSegment] = useState('all');
  const [query, setQuery] = useState('');
  const isSearching = query.trim() !== '';
  const result = ITEM_SEGMENTS.find((candidate) => candidate.key === segment)?.result;
  const pageSize = isSearching ? SEARCH_PAGE_SIZE : STANDARD_PAGE_SIZE;
  const items = useMonthlyRunItems(monthlyRunId, { page: isSearching ? 0 : page - 1, size: pageSize, result });
  const counts = segmentCounts(counters);
  const loadedItems = items.data?.items;
  const data = useMemo(() => {
    const loaded = loadedItems ?? [];
    return isSearching ? loaded.filter((item) => matchesStudentQuery(item, query)) : loaded;
  }, [isSearching, loadedItems, query]);
  const total = isSearching ? data.length : (items.data?.total ?? 0);
  const totalPages = Math.max(1, Math.ceil(total / STANDARD_PAGE_SIZE));
  const searchIsPartial = isSearching && (items.data?.total ?? 0) > SEARCH_PAGE_SIZE;

  const columns = useMemo(
    () => [
      {
        id: 'student',
        header: 'Alumno',
        accessorFn: studentLabel,
        cell: ({ row }) => (
          <div className="flex min-w-0 flex-col">
            <span className="font-semibold text-ink">{studentLabel(row.original)}</span>
            {row.original.studentEmail && <span className="truncate text-xs text-ink-faint">{row.original.studentEmail}</span>}
          </div>
        ),
        meta: { cardTitle: true },
      },
      {
        id: 'concept',
        header: 'Concepto',
        accessorFn: conceptLabel,
        meta: { filterable: true, filterTitle: 'concepto' },
      },
      {
        id: 'amount',
        header: 'Importe',
        accessorFn: (item) => (item.amount ? Number(item.amount.amount) : null),
        cell: ({ row }) => <span className="tabular-nums">{row.original.amount ? formatMoneyTrimmed(row.original.amount) : '—'}</span>,
        meta: { align: 'right' },
      },
      {
        id: 'state',
        header: 'Estado',
        accessorFn: (item) => ITEM_STATE_LABELS[item.result] ?? item.result,
        cell: ({ row }) => {
          const item = row.original;
          const showReason = isRetryableResult(item.result) && item.message;
          return (
            <div className="flex flex-col items-start gap-1">
              <StatusPill tone={ITEM_STATE_TONES[item.result] ?? 'neutral'}>{ITEM_STATE_LABELS[item.result] ?? item.result}</StatusPill>
              {showReason && <span className="text-xs text-danger">{item.message}</span>}
            </div>
          );
        },
        meta: { filterable: true, filterTitle: 'estado' },
      },
    ],
    [],
  );

  function changeSegment(next) {
    setSegment(next);
    setPage(1);
  }

  return (
    <div className="flex flex-col gap-3">
      <Buscador value={query} onChange={setQuery} placeholder="Buscar por alumno" ariaLabel="Buscar por alumno" />
      <KpiSegmentedGroup label="Filtrar ítems por estado">
        {ITEM_SEGMENTS.map(({ key, label }) => (
          <KpiFilterChip key={key} variant="segmented" label={label} count={counts[key]} pressed={segment === key} onClick={() => changeSegment(key)} />
        ))}
      </KpiSegmentedGroup>
      {searchIsPartial && (
        <Notice tone="warning" role="status">
          La búsqueda mira los primeros {SEARCH_PAGE_SIZE} ítems de esta vista. Filtrá por estado para acotarla.
        </Notice>
      )}
      <DataTable
        pagination={{ page: isSearching ? 1 : page, totalPages, totalCount: total, pageSize: STANDARD_PAGE_SIZE }}
        onPageChange={setPage}
        isFetching={items.isFetching && !items.isLoading}
        columns={columns}
        data={data}
        getRowId={(item) => String(item.id)}
        isLoading={items.isLoading}
        isError={items.isError}
        onRetry={items.refetch}
        errorMessage="No pudimos cargar los ítems de la corrida."
        emptyState={
          isSearching ? (
            <EmptyState variant="filtered" title="No hay alumnos con esa búsqueda" description="Probá con otro nombre o correo." onClearFilters={() => setQuery('')} />
          ) : (
            <EmptyState icon={Inbox} title="No hay ítems en esta vista" />
          )
        }
        renderExpanded={(row) => <ItemDetail item={row.original} monthlyRunId={monthlyRunId} />}
        expandLabel={(item) => `Ver detalle de ${studentLabel(item)}`}
        caption="Ítems de la emisión mensual"
        minWidth={640}
      />
    </div>
  );
}
