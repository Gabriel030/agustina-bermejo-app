import { useMemo, useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { ClipboardList } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { PageContainer } from '@/components/PageContainer';
import { EmptyState } from '@/components/EmptyState';
import { StatusPill } from '@/components/StatusPill';
import { DataTable } from '@/components/table/DataTable';
import { TableToolbar } from '@/components/table/TableToolbar';
import { countActiveFilters } from '@/components/table/filterState';
import { useReviewBasePath } from '@/features/enrollment/hooks/useReviewBasePath';
import { WAITLIST_FULL_LIST_SIZE, useProgramWaitlistSummary, useWaitlists } from '@/features/enrollment/hooks/useWaitlists';
import { WAITLIST_KIND_LABEL, expiryUrgency, waitlistPath } from '@/features/enrollment/lib/waitlist';
import { formatearFecha } from '@/lib/comisiones';
import { useDebouncedValue } from '@/hooks/useDebouncedValue';

const SEARCH_DEBOUNCE_MS = 300;
const SEARCH_LABEL = 'Buscar por persona o comisión';
const FREE_SEAT_LABEL = 'Con lugar libre';
const FULL_LABEL = 'Completa';
const UNLIMITED_LABEL = 'Sin límite';
const NO_EXPIRY_LABEL = 'Sin vencimiento';
const SOON_LABEL = 'Vence pronto';
const LATER_LABEL = 'Más adelante';

function capacityLabel(queue) {
  if (queue.capacity == null) return UNLIMITED_LABEL;
  return queue.free > 0 ? FREE_SEAT_LABEL : FULL_LABEL;
}

function expiryLabel(queue) {
  if (!queue.nextExpiry) return NO_EXPIRY_LABEL;
  return expiryUrgency(queue.nextExpiry) ? SOON_LABEL : LATER_LABEL;
}

function CapacityCell({ queue }) {
  if (queue.capacity == null) return <span className="tabular-nums text-ink">{queue.occupied} · sin límite</span>;
  return (
    <div className="flex flex-wrap items-center gap-2">
      <span className="tabular-nums text-ink">
        {queue.occupied} / {queue.capacity}
      </span>
      {queue.free > 0 && (
        <StatusPill tone="success" dot>
          {queue.free === 1 ? '1 lugar libre' : `${queue.free} lugares libres`}
        </StatusPill>
      )}
    </div>
  );
}

function ExpiryCell({ queue }) {
  if (!queue.nextExpiry) return <span className="text-ink-faint">—</span>;
  const urgency = expiryUrgency(queue.nextExpiry);
  return (
    <div className="flex flex-wrap items-center gap-2">
      <span className="tabular-nums text-size-13 text-ink">{formatearFecha(queue.nextExpiry)}</span>
      {urgency && <StatusPill tone={urgency.tone}>Vence pronto</StatusPill>}
    </div>
  );
}

function buildColumns() {
  return [
    {
      id: 'name',
      header: 'Comisión o curso',
      accessorFn: (queue) => queue.name,
      meta: { stickyStart: true, cardTitle: true, filterable: true, filterType: 'text', filterTitle: 'Comisión o curso', headerClassName: 'min-w-[200px]' },
      cell: ({ row }) => (
        <span className="whitespace-normal font-heading text-size-14 font-semibold leading-tight text-ink">{row.original.name}</span>
      ),
    },
    {
      id: 'kind',
      header: 'Tipo',
      accessorFn: (queue) => WAITLIST_KIND_LABEL[queue.kind] ?? queue.kind,
      meta: { filterable: true, filterTitle: 'Tipo' },
      cell: ({ row }) => <span className="text-size-13 text-ink">{WAITLIST_KIND_LABEL[row.original.kind] ?? row.original.kind}</span>,
    },
    {
      id: 'term',
      header: 'Período',
      accessorFn: (queue) => queue.termName,
      meta: { filterable: true, filterTitle: 'Período' },
      cell: ({ row }) => <span className="text-size-13 text-ink-soft">{row.original.termName}</span>,
    },
    {
      id: 'capacity',
      header: 'Cupo',
      accessorFn: capacityLabel,
      sortingFn: (a, b) => (a.original.free ?? -1) - (b.original.free ?? -1),
      meta: { filterable: true, filterTitle: 'Cupo' },
      cell: ({ row }) => <CapacityCell queue={row.original} />,
    },
    {
      id: 'expiry',
      header: 'Vence',
      accessorFn: expiryLabel,
      sortingFn: (a, b) => (a.original.nextExpiry ?? '9999-12-31').localeCompare(b.original.nextExpiry ?? '9999-12-31'),
      meta: { filterable: true, filterTitle: 'Vencimiento' },
      cell: ({ row }) => <ExpiryCell queue={row.original} />,
    },
    {
      id: 'waiting',
      header: 'Esperando',
      accessorFn: (queue) => String(queue.waiting),
      sortingFn: (a, b) => a.original.waiting - b.original.waiting,
      meta: { filterable: true, filterTitle: 'Esperando', align: 'right', headerClassName: 'text-right' },
      cell: ({ row }) => <span className="font-heading text-size-20 font-bold tabular-nums text-ink">{row.original.waiting}</span>,
    },
  ];
}

const CAPACITY_COLUMN_ID = 'capacity';

function initialColumnFilters(searchParams) {
  return searchParams.get('withFreeSeat') === 'true' ? [{ id: CAPACITY_COLUMN_ID, value: [FREE_SEAT_LABEL] }] : [];
}

export function ListasDeEspera() {
  const navigate = useNavigate();
  const basePath = useReviewBasePath();
  const [searchParams, setSearchParams] = useSearchParams();
  const programId = searchParams.get('programId');
  const programQueues = useProgramWaitlistSummary(programId);
  const [columnFilters, setColumnFilters] = useState(() => initialColumnFilters(searchParams));
  const [query, setQuery] = useState('');
  const needle = useDebouncedValue(query.trim(), SEARCH_DEBOUNCE_MS);
  const waitlists = useWaitlists({ q: needle, page: 0, size: WAITLIST_FULL_LIST_SIZE });
  const columns = useMemo(() => buildColumns(), []);
  const allRows = waitlists.data?.items ?? [];
  const rows = programId
    ? allRows.filter((queue) => queue.kind === 'PROGRAM_SECTION' && programQueues.data?.sectionIds.includes(queue.id))
    : allRows;
  const activeFilters = countActiveFilters(columnFilters) + (needle ? 1 : 0);

  function clearFilters() {
    setColumnFilters([]);
    setQuery('');
  }

  return (
    <PageContainer
      title="Listas de espera"
      description="Quién espera lugar, en qué orden y hasta cuándo."
    >
      <div className="flex flex-col gap-3">
        <TableToolbar
          search={query}
          onSearchChange={setQuery}
          searchLabel={SEARCH_LABEL}
          searchPlaceholder={SEARCH_LABEL}
          activeFilters={activeFilters}
          onClearFilters={clearFilters}
        />
        {programId && (
          <p className="text-size-13 text-ink-faint">
            Mostrás solo las comisiones con gente de una carrera esperando.{' '}
            <Button type="button" variant="link" className="min-h-11" onClick={() => setSearchParams({}, { replace: true })}>
              Ver todas
            </Button>
          </p>
        )}
        <DataTable
          compact
          columns={columns}
          data={rows}
          getRowId={(queue) => `${queue.kind}-${queue.id}`}
          minWidth={760}
          isLoading={waitlists.isLoading || programQueues.isLoading}
          isError={waitlists.isError || programQueues.isError}
          onRetry={() => {
            waitlists.refetch();
            if (programId) programQueues.refetch();
          }}
          errorMessage="No pudimos cargar las listas de espera"
          caption="Listas de espera"
          columnFilters={columnFilters}
          onColumnFiltersChange={setColumnFilters}
          onRowClick={(queue) => navigate(`${basePath}/${waitlistPath(queue.kind, queue.id)}`)}
          emptyState={
            activeFilters > 0 ? (
              <EmptyState variant="filtered" title="Ninguna lista coincide" description="Probá quitar algún filtro." onClearFilters={clearFilters} />
            ) : (
              <EmptyState
                icon={ClipboardList}
                title="Nadie está esperando"
                description="Cuando una comisión se llene y alguien se anote, aparece acá."
              />
            )
          }
        />
      </div>
    </PageContainer>
  );
}
