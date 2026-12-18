import { useMemo, useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { Armchair, ClipboardList, Clock } from 'lucide-react';
import { PageContainer } from '@/components/PageContainer';
import { Buscador } from '@/components/Buscador';
import { EmptyState } from '@/components/EmptyState';
import { StatusPill } from '@/components/StatusPill';
import { Button } from '@/components/ui/button';
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select';
import { DataTable } from '@/components/table/DataTable';
import { useReviewBasePath } from '@/features/enrollment/hooks/useReviewBasePath';
import { WAITLIST_FULL_LIST_SIZE, useWaitlists } from '@/features/enrollment/hooks/useWaitlists';
import {
  EXPIRING_WITHIN_DAYS,
  WAITLIST_KIND_LABEL,
  WAITLIST_KIND_OPTIONS,
  expiryUrgency,
  waitlistPath,
} from '@/features/enrollment/lib/waitlist';
import { formatearFecha } from '@/lib/comisiones';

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
      meta: { stickyStart: true, cardTitle: true, headerClassName: 'min-w-[200px]' },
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

export function ListasDeEspera() {
  const navigate = useNavigate();
  const basePath = useReviewBasePath();
  const [kind, setKind] = useState('ALL');
  const [searchParams] = useSearchParams();
  const [expiringSoon, setExpiringSoon] = useState(false);
  const [withFreeSeat, setWithFreeSeat] = useState(searchParams.get('withFreeSeat') === 'true');
  const [query, setQuery] = useState('');
  const waitlists = useWaitlists({
    kind,
    expiringWithinDays: expiringSoon ? EXPIRING_WITHIN_DAYS : null,
    withFreeSeat,
    page: 0,
    size: WAITLIST_FULL_LIST_SIZE,
  });
  const columns = useMemo(() => buildColumns(), []);
  const needle = query.trim().toLowerCase();
  const rows = (waitlists.data?.items ?? []).filter((queue) => queue.name.toLowerCase().includes(needle));
  const isFiltered = kind !== 'ALL' || expiringSoon || withFreeSeat || needle !== '';

  function clearFilters() {
    setKind('ALL');
    setExpiringSoon(false);
    setWithFreeSeat(false);
    setQuery('');
  }

  return (
    <PageContainer
      title="Listas de espera"
      description="Quién espera lugar, en qué orden y hasta cuándo."
    >
      <div className="flex flex-col gap-3">
        <Buscador
          ariaLabel="Buscar por comisión"
          placeholder="Buscar por comisión"
          value={query}
          onChange={setQuery}
        />
        <div className="flex flex-wrap items-center gap-3">
          <Select value={kind} onValueChange={setKind}>
            <SelectTrigger aria-label="Filtrar por tipo" className="h-11 w-auto min-w-44 data-[size=default]:h-11 md:h-8 md:data-[size=default]:h-8">
              <SelectValue />
            </SelectTrigger>
            <SelectContent>
              {WAITLIST_KIND_OPTIONS.map((option) => (
                <SelectItem key={option.value} value={option.value}>
                  {option.label}
                </SelectItem>
              ))}
            </SelectContent>
          </Select>
          <Button
            type="button"
            variant={expiringSoon ? 'default' : 'outline'}
            className="h-11 md:h-8"
            aria-pressed={expiringSoon}
            onClick={() => setExpiringSoon((current) => !current)}
          >
            <Clock className="h-4 w-4" aria-hidden="true" />
            Vence en {EXPIRING_WITHIN_DAYS} días
          </Button>
          <Button
            type="button"
            variant={withFreeSeat ? 'default' : 'outline'}
            className="h-11 md:h-8"
            aria-pressed={withFreeSeat}
            onClick={() => setWithFreeSeat((current) => !current)}
          >
            <Armchair className="h-4 w-4" aria-hidden="true" />
            Con cupo libre
          </Button>
        </div>
        <DataTable
          compact
          columns={columns}
          data={rows}
          getRowId={(queue) => `${queue.kind}-${queue.id}`}
          minWidth={760}
          isLoading={waitlists.isLoading}
          isError={waitlists.isError}
          onRetry={waitlists.refetch}
          errorMessage="No pudimos cargar las listas de espera"
          caption="Listas de espera"
          onRowClick={(queue) => navigate(`${basePath}/${waitlistPath(queue.kind, queue.id)}`)}
          emptyState={
            isFiltered ? (
              <EmptyState
                title="Ninguna lista coincide"
                description="Probá quitar algún filtro."
                action={<Button variant="outline" onClick={clearFilters}>Quitar filtros</Button>}
              />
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
