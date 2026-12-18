import { useMemo, useState } from 'react';
import { Plus } from 'lucide-react';
import { Link, useNavigate } from 'react-router-dom';
import { Buscador } from '@/components/Buscador';
import { EmptyState } from '@/components/EmptyState';
import { KpiFilterChip } from '@/components/KpiFilterChip';
import { KpiSegmentedGroup } from '@/components/KpiSegmentedGroup';
import { PageContainer } from '@/components/PageContainer';
import { StatusPill } from '@/components/StatusPill';
import { DataTable } from '@/components/table/DataTable';
import { Button } from '@/components/ui/button';
import { formatDate } from '@/lib/billing';
import { useBroadcastList } from '../hooks/useBroadcasts';
import { BROADCAST_STATUS, CATEGORY_LABEL, CHANNEL_LABEL, STATUS_FILTERS } from '../lib/broadcastLabels';

const ALL_STATUSES = 'ALL';
const NUMERIC_META = { align: 'right' };

function totalRecipients(broadcast) {
  return Object.values(broadcast.recipientCounts ?? {}).reduce((sum, count) => sum + count, 0);
}

function deliveredRecipients(broadcast) {
  const counts = broadcast.recipientCounts ?? {};
  return (counts.SENT ?? 0) + (counts.DONE ?? 0);
}

const COLUMNS = [
  {
    id: 'name',
    header: 'Asunto',
    accessorFn: (broadcast) => broadcast.name,
    cell: ({ row }) => (
      <Link to={String(row.original.id)} className="font-semibold text-ink underline-offset-2 hover:underline">
        {row.original.name}
      </Link>
    ),
    meta: { cardTitle: true, filterable: true, filterType: 'text', filterTitle: 'asunto' },
  },
  {
    id: 'channel',
    header: 'Canal',
    accessorFn: (broadcast) => CHANNEL_LABEL[broadcast.channel] ?? broadcast.channel,
    cell: ({ row }) => <StatusPill tone="neutral" icon={null}>{CHANNEL_LABEL[row.original.channel] ?? row.original.channel}</StatusPill>,
    meta: { filterable: true, filterTitle: 'canal' },
  },
  {
    id: 'reach',
    header: 'Alcance',
    accessorFn: totalRecipients,
    cell: ({ row }) => <span className="tabular-nums">{totalRecipients(row.original)}</span>,
    meta: NUMERIC_META,
  },
  {
    id: 'delivered',
    header: 'Entregados',
    accessorFn: deliveredRecipients,
    cell: ({ row }) => <span className="tabular-nums">{deliveredRecipients(row.original)}</span>,
    meta: NUMERIC_META,
  },
  {
    id: 'createdAt',
    header: 'Fecha',
    accessorFn: (broadcast) => broadcast.createdAt?.slice(0, 10) ?? '',
    cell: ({ row }) => formatDate(row.original.createdAt),
    meta: { filterable: true, filterType: 'range', rangeKind: 'date', filterTitle: 'fecha' },
  },
  {
    id: 'status',
    header: 'Estado',
    accessorFn: (broadcast) => BROADCAST_STATUS[broadcast.status]?.label ?? broadcast.status,
    cell: ({ row }) => {
      const status = BROADCAST_STATUS[row.original.status];
      return (
        <StatusPill tone={status?.tone} icon={status?.icon}>
          {status?.label ?? row.original.status}
        </StatusPill>
      );
    },
    meta: { filterable: true, filterTitle: 'estado' },
  },
  {
    id: 'category',
    header: 'Categoría',
    accessorFn: (broadcast) => CATEGORY_LABEL[broadcast.category] ?? broadcast.category,
    meta: { filterable: true, filterTitle: 'categoría' },
  },
  {
    id: 'confirmedAt',
    header: 'Confirmada',
    accessorFn: (broadcast) => broadcast.confirmedAt?.slice(0, 10) ?? '',
    cell: ({ row }) => (row.original.confirmedAt ? formatDate(row.original.confirmedAt) : '—'),
  },
];

const HIDDEN_BY_DEFAULT = { category: false, confirmedAt: false };

function NewBroadcastButton() {
  return (
    <Button asChild variant="primary" className="h-11 w-full md:h-10 md:w-auto">
      <Link to="nuevo">
        <Plus aria-hidden="true" />
        Nuevo envío
      </Link>
    </Button>
  );
}

function matchesSearch(broadcast, search) {
  const term = search.trim().toLowerCase();
  return !term || broadcast.name.toLowerCase().includes(term);
}

export function BroadcastListPage() {
  const navigate = useNavigate();
  const [status, setStatus] = useState(ALL_STATUSES);
  const [search, setSearch] = useState('');
  const { data, isLoading, isError, error, refetch } = useBroadcastList();
  const broadcasts = useMemo(() => data?.items ?? [], [data]);

  const counts = useMemo(() => {
    const byStatus = Object.fromEntries(STATUS_FILTERS.map((value) => [value, 0]));
    broadcasts.forEach((broadcast) => {
      if (broadcast.status in byStatus) byStatus[broadcast.status] += 1;
    });
    return { [ALL_STATUSES]: broadcasts.length, ...byStatus };
  }, [broadcasts]);

  const visible = broadcasts.filter(
    (broadcast) => (status === ALL_STATUSES || broadcast.status === status) && matchesSearch(broadcast, search),
  );
  const isFiltered = status !== ALL_STATUSES || search.trim() !== '';

  if (error?.status === 403) {
    return (
      <PageContainer title="Comunicaciones" description="Registro de envíos masivos.">
        <EmptyState
          variant="forbidden"
          title="No tenés acceso a Comunicaciones"
          description="Tu usuario no puede enviar ni ver comunicaciones. Pedí el permiso a Dirección."
        />
      </PageContainer>
    );
  }

  const countLabel = (value) => (isLoading || isError ? '–' : counts[value]);

  return (
    <PageContainer title="Comunicaciones" description="Registro de envíos masivos." action={<NewBroadcastButton />}>
      <KpiSegmentedGroup label="Filtrar por estado">
        <KpiFilterChip
          variant="segmented"
          label="Todos"
          count={countLabel(ALL_STATUSES)}
          pressed={status === ALL_STATUSES}
          onClick={() => setStatus(ALL_STATUSES)}
        />
        {STATUS_FILTERS.map((value) => (
          <KpiFilterChip
            key={value}
            variant="segmented"
            label={BROADCAST_STATUS[value].label}
            count={countLabel(value)}
            pressed={status === value}
            onClick={() => setStatus(value)}
          />
        ))}
      </KpiSegmentedGroup>
      {(broadcasts.length > 0 || isFiltered) && (
        <Buscador value={search} onChange={setSearch} placeholder="Buscar por asunto" ariaLabel="Buscar por asunto" />
      )}
      <DataTable
        columns={COLUMNS}
        data={visible}
        getRowId={(broadcast) => String(broadcast.id)}
        isLoading={isLoading}
        isError={isError}
        onRetry={refetch}
        errorMessage="No pudimos cargar las comunicaciones. Revisá tu conexión y probá de nuevo."
        initialSorting={[{ id: 'createdAt', desc: true }]}
        initialColumnVisibility={HIDDEN_BY_DEFAULT}
        onRowClick={(broadcast) => navigate(String(broadcast.id))}
        minWidth={820}
        caption="Envíos masivos"
        emptyState={
          isFiltered ? (
            <EmptyState variant="filtered" title="Ningún envío coincide" description="Probá con otro estado o con otro asunto." />
          ) : (
            <EmptyState title="Todavía no hay comunicaciones" description="Cuando crees un envío masivo, vas a ver acá su estado y avance." />
          )
        }
      />
    </PageContainer>
  );
}
