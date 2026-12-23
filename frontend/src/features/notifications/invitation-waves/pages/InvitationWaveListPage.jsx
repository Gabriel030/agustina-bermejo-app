import { useEffect, useMemo, useState } from 'react';
import { Plus } from 'lucide-react';
import { Link, useNavigate } from 'react-router-dom';
import { Buscador } from '@/components/Buscador';
import { EmptyState } from '@/components/EmptyState';
import { PageContainer } from '@/components/PageContainer';
import { DataTable } from '@/components/table/DataTable';
import { Button } from '@/components/ui/button';
import { formatInstantDate, invitedCount } from '../lib/invitationWaveMath';
import { WAVE_STATUS } from '../lib/invitationWaveLabels';
import { NoAccessState } from '../components/NoAccessState';
import { TemporaryPasswordSettingsCard } from '../components/TemporaryPasswordSettingsCard';
import { WaveStatusPill } from '../components/WaveStatusPill';
import { useInvitationsBasePath } from '../hooks/useInvitationsBasePath';
import { useInvitationWaveAccess, useInvitationWaves } from '../hooks/useInvitationWaves';

const LIST_SIZE = 200;
const READ_PERMISSION = 'notification.read_invitation_waves';
const NUMERIC_META = { align: 'right' };

function matchesSearch(wave, search) {
  const term = search.trim().toLowerCase();
  if (!term) return true;
  return `${wave.name} ${wave.importBatchName ?? ''}`.toLowerCase().includes(term);
}

function buildColumns(basePath) {
  return [
    {
      id: 'name',
      header: 'Oleada',
      accessorFn: (wave) => wave.name,
      cell: ({ row }) => (
        <Link to={`${basePath}/${row.original.id}`} className="font-semibold text-ink underline-offset-2 hover:underline">
          {row.original.name}
        </Link>
      ),
      meta: { cardTitle: true, filterable: true, filterType: 'text', filterTitle: 'oleada' },
    },
    {
      id: 'batch',
      header: 'Lote',
      accessorFn: (wave) => wave.importBatchName ?? '—',
      meta: { filterable: true, filterTitle: 'lote' },
    },
    {
      id: 'recipients',
      header: 'Destinatarios',
      accessorFn: (wave) => wave.invitableCount ?? 0,
      cell: ({ row }) => <span className="tabular-nums">{row.original.invitableCount ?? 0}</span>,
      meta: NUMERIC_META,
    },
    {
      id: 'sent',
      header: 'Enviados',
      accessorFn: invitedCount,
      cell: ({ row }) => <span className="tabular-nums">{invitedCount(row.original)}</span>,
      meta: NUMERIC_META,
    },
    {
      id: 'activated',
      header: 'Activaron',
      accessorFn: (wave) => wave.activatedTotal ?? 0,
      cell: ({ row }) => <span className="tabular-nums">{row.original.activatedTotal ?? 0}</span>,
      meta: NUMERIC_META,
    },
    {
      id: 'createdAt',
      header: 'Fecha',
      accessorFn: (wave) => wave.createdAt?.slice(0, 10) ?? '',
      cell: ({ row }) => formatInstantDate(row.original.createdAt),
      meta: { filterable: true, filterType: 'range', rangeKind: 'date', filterTitle: 'fecha' },
    },
    {
      id: 'status',
      header: 'Estado',
      accessorFn: (wave) => WAVE_STATUS[wave.status]?.label ?? wave.status,
      cell: ({ row }) => <WaveStatusPill status={row.original.status} />,
      meta: { filterable: true, filterTitle: 'estado' },
    },
  ];
}

function NewWaveButton({ basePath }) {
  return (
    <Button asChild variant="primary" className="h-11 w-full md:h-10 md:w-auto">
      <Link to={`${basePath}/nueva`}>
        <Plus aria-hidden="true" />
        Nueva oleada
      </Link>
    </Button>
  );
}

export function InvitationWaveListPage() {
  const navigate = useNavigate();
  const basePath = useInvitationsBasePath();
  const access = useInvitationWaveAccess();
  const [search, setSearch] = useState('');
  const query = useInvitationWaves({ page: 1, size: LIST_SIZE, enabled: access.read });
  const columns = useMemo(() => buildColumns(basePath), [basePath]);
  const forbidden = !access.read || query.error?.status === 403;
  const { deny, read } = access;

  useEffect(() => {
    if (read && query.error?.status === 403) deny('read');
  }, [read, query.error, deny]);

  const description = 'Oleadas de invitaciones para que ingresantes y alumnos creen su cuenta.';

  if (forbidden) {
    return (
      <PageContainer title="Invitaciones" description={description}>
        <NoAccessState permission={READ_PERMISSION} />
      </PageContainer>
    );
  }

  const waves = query.data?.items ?? [];
  const visible = waves.filter((wave) => matchesSearch(wave, search));
  const searching = search.trim() !== '';
  const emptyState = searching ? (
    <EmptyState variant="filtered" title="Ninguna oleada coincide" description="Probá con otro nombre de oleada o de lote." />
  ) : (
    <EmptyState
      title="Todavía no hay oleadas"
      description="Una oleada invita por mail, de a tandas, a las personas de un lote importado. Creá la primera para empezar."
      action={access.manage ? undefined : <p className="text-size-14 text-ink-faint">Un ADMIN o Administrativo con permiso puede crearla.</p>}
    />
  );

  return (
    <PageContainer title="Invitaciones" description={description} action={access.manage ? <NewWaveButton basePath={basePath} /> : null}>
      <TemporaryPasswordSettingsCard access={access} />
      <Buscador value={search} onChange={setSearch} placeholder="Buscar oleada o lote" ariaLabel="Buscar oleada o lote" />
      <DataTable
        columns={columns}
        data={visible}
        getRowId={(wave) => String(wave.id)}
        isLoading={query.isLoading}
        isError={query.isError}
        onRetry={query.refetch}
        errorMessage="No pudimos cargar las oleadas."
        initialSorting={[{ id: 'createdAt', desc: true }]}
        onRowClick={(wave) => navigate(`${basePath}/${wave.id}`)}
        minWidth={820}
        caption="Oleadas de invitación"
        emptyState={emptyState}
      />
    </PageContainer>
  );
}
