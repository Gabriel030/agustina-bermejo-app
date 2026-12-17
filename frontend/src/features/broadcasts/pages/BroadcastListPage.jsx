import { useState } from 'react';
import { Plus, Lock, Send } from 'lucide-react';
import { Link, useNavigate } from 'react-router-dom';
import { PageContainer } from '@/components/PageContainer';
import { Card } from '@/components/Card';
import { KpiFilterChip } from '@/components/KpiFilterChip';
import { KpiSegmentedGroup } from '@/components/KpiSegmentedGroup';
import { EmptyState } from '@/components/EmptyState';
import { StatusPill } from '@/components/StatusPill';
import { DataTable } from '@/components/table/DataTable';
import { Button } from '@/components/ui/button';
import { formatDateTime } from '@/lib/billing';
import { useBroadcastList } from '../hooks/useBroadcasts';
import { BROADCAST_STATUS, CATEGORY_LABEL, CHANNEL_LABEL, STATUS_FILTERS } from '../lib/broadcastLabels';

const PAGE_SIZE = 20;

const COLUMNS = [
  { accessorKey: 'name', header: 'Comunicación', meta: { stickyStart: true, cardTitle: true } },
  { id: 'channel', header: 'Canal', cell: ({ row }) => CHANNEL_LABEL[row.original.channel] ?? row.original.channel },
  { id: 'category', header: 'Categoría', cell: ({ row }) => CATEGORY_LABEL[row.original.category] ?? row.original.category },
  {
    accessorKey: 'status',
    header: 'Estado',
    cell: ({ row }) => {
      const status = BROADCAST_STATUS[row.original.status];
      return <StatusPill tone={status?.tone}>{status?.label ?? row.original.status}</StatusPill>;
    },
  },
  { accessorKey: 'createdAt', header: 'Creada', cell: ({ row }) => formatDateTime(row.original.createdAt) },
  {
    accessorKey: 'confirmedAt',
    header: 'Confirmada',
    cell: ({ row }) => (row.original.confirmedAt ? formatDateTime(row.original.confirmedAt) : '—'),
  },
];

function NewBroadcastButton() {
  return (
    <Button asChild variant="primary" className="min-h-11 md:min-h-8">
      <Link to="nuevo">
        <Plus aria-hidden="true" />
        Nuevo envío
      </Link>
    </Button>
  );
}

export function BroadcastListPage() {
  const navigate = useNavigate();
  const [status, setStatus] = useState(null);
  const [page, setPage] = useState(1);
  const { data, isLoading, isError, error, refetch } = useBroadcastList(status, page);
  const totalPages = Math.max(1, Math.ceil((data?.totalElements ?? 0) / PAGE_SIZE));

  function selectStatus(next) {
    setStatus(next);
    setPage(1);
  }

  if (error?.status === 403) {
    return (
      <PageContainer title="Comunicaciones" description="Registro de envíos masivos.">
        <Card className="flex flex-1 flex-col p-8 sm:p-12" role="note">
          <EmptyState
            icon={Lock}
            title="No tenés acceso a Comunicaciones"
            description="Tu usuario no puede enviar ni ver comunicaciones. Pedí el permiso a Dirección."
          />
        </Card>
      </PageContainer>
    );
  }

  return (
    <PageContainer title="Comunicaciones" description="Registro de envíos masivos." action={<NewBroadcastButton />}>
      <KpiSegmentedGroup label="Filtrar por estado">
        <KpiFilterChip variant="segmented" label="Todos" pressed={status === null} onClick={() => selectStatus(null)} />
        {STATUS_FILTERS.map((value) => (
          <KpiFilterChip
            key={value}
            variant="segmented"
            label={BROADCAST_STATUS[value].label}
            pressed={status === value}
            onClick={() => selectStatus(value)}
          />
        ))}
      </KpiSegmentedGroup>
      <Card className="p-2 sm:p-4">
        <DataTable
          pagination={{ page: page, totalPages: totalPages, totalCount: data?.totalElements ?? 0 }}
          onPageChange={setPage}
          columns={COLUMNS}
          data={data?.items ?? []}
          getRowId={(broadcast) => String(broadcast.id)}
          isLoading={isLoading}
          isError={isError}
          onRetry={refetch}
          errorMessage="No pudimos cargar las comunicaciones. Revisá tu conexión y probá de nuevo."
          onRowClick={(row) => navigate(String(row.original.id))}
          emptyState={
            <EmptyState
              icon={Send}
              title="Todavía no hay comunicaciones"
              description="Cuando crees un envío masivo, vas a ver acá su estado y avance."
            />
          }
        />
      </Card>
    </PageContainer>
  );
}
