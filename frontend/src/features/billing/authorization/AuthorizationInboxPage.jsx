import { useMemo, useState } from 'react';
import { useActiveRole } from '@/hooks/useActiveRole';
import { CheckCircle2, Clock, ListChecks, Undo2 } from 'lucide-react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { EmbeddablePage } from '@/components/EmbeddablePage';
import { StatCard } from '@/components/StatCard';
import { EmptyState } from '@/components/EmptyState';
import { InfoTip } from '@/components/charts/InfoTip';
import { KpiFilterChip } from '@/components/KpiFilterChip';
import { KpiSegmentedGroup } from '@/components/KpiSegmentedGroup';
import { DataTable } from '@/components/table/DataTable';
import { TableToolbar } from '@/components/table/TableToolbar';
import { useAuth } from '@/context/AuthContext';
import { formatMoney } from '@/lib/billing';
import { useAuthorizationRequests } from '../hooks/useAuthorizationRequests';
import { WithdrawRequestDialog } from './WithdrawRequestDialog';
import { buildAuthorizationColumns } from './authorizationColumns';
import {
  detailPath,
  HISTORY_STATUSES,
  INBOX_PAGE_SIZE,
  isExpiringSoon,
  PENDING_STATUSES,
  sumRefundAmount,
} from './authorizationRequests';
import { useCan } from '@/hooks/useCan';

const PENDING_SEARCH = { statuses: PENDING_STATUSES, sort: 'EXPIRES_ON', descending: false };
const HISTORY_SEARCH = { statuses: HISTORY_STATUSES, sort: 'REQUESTED_AT', descending: true };

function normalize(text) {
  return text.normalize('NFD').replace(/[̀-ͯ]/g, '').toLowerCase();
}

function emptyStateFor({ decides, history, searching }) {
  if (searching) {
    return { title: 'Nada coincide con la búsqueda', description: 'Cambiá lo que escribiste para ver más pedidos.' };
  }
  if (history) {
    return { title: 'Todavía no hay decisiones', description: 'Lo que se decida o se retire aparece acá.' };
  }
  if (decides) {
    return { title: 'Nada espera tu decisión', description: 'Cuando alguien pida algo que necesite tu aprobación, aparece acá.' };
  }
  return { title: 'No tenés pedidos pendientes', description: 'Los pedidos que mandes a Dirección se ven acá hasta que se decidan.' };
}

export function AuthorizationInboxPage({ embedded = false }) {
  const { usuario } = useAuth();
  const navigate = useNavigate();
  const { roleBase } = useActiveRole();
  const decides = useCan('billing.decide_authorization_request');

  const [searchParams, setSearchParams] = useSearchParams();
  const [pendingPage, setPendingPage] = useState(0);
  const [historyPage, setHistoryPage] = useState(0);
  const [search, setSearch] = useState('');
  const [withdrawing, setWithdrawing] = useState(null);

  const history = !PENDING_STATUSES.includes(searchParams.get('status')) && searchParams.get('tab') === 'history';
  const tab = history ? 'history' : 'pending';

  function changeTab(value) {
    setSearchParams(
      (current) => {
        const next = new URLSearchParams(current);
        if (value === 'history') {
          next.set('tab', 'history');
          next.delete('status');
        } else {
          next.delete('tab');
          next.set('status', PENDING_STATUSES[0]);
        }
        return next;
      },
      { replace: true },
    );
  }
  const pendingQuery = useAuthorizationRequests({ ...PENDING_SEARCH, page: pendingPage, size: INBOX_PAGE_SIZE });
  const historyQuery = useAuthorizationRequests({ ...HISTORY_SEARCH, page: historyPage, size: INBOX_PAGE_SIZE });
  const query = history ? historyQuery : pendingQuery;
  const page = history ? historyPage : pendingPage;

  const pendingItems = useMemo(() => pendingQuery.data?.items ?? [], [pendingQuery.data]);
  const pendingTotal = pendingQuery.data?.totalElements;
  const expiringSoon = pendingItems.filter((request) => isExpiringSoon(request)).length;
  const toReturn = sumRefundAmount(pendingItems);

  const items = useMemo(() => {
    const loaded = query.data?.items ?? [];
    if (!search.trim()) return loaded;
    const term = normalize(search.trim());
    return loaded.filter((request) => normalize(`${request.studentName ?? ''} ${request.summary}`).includes(term));
  }, [query.data, search]);

  const columns = useMemo(
    () => buildAuthorizationColumns({ decides, history, user: usuario, roleBase, onWithdraw: setWithdrawing }),
    [decides, history, usuario, roleBase],
  );

  const totalPages = Math.max(1, Math.ceil((query.data?.totalElements ?? 0) / INBOX_PAGE_SIZE));
  const empty = emptyStateFor({ decides, history, searching: search.trim() !== '' });
  const pendingLabel = decides ? 'Pendientes' : 'Abiertos';
  const historyLabel = decides ? 'Historial' : 'Resueltos';
  const historyTotal = historyQuery.data?.totalElements;

  function changePage(next) {
    if (history) setHistoryPage(next - 1);
    else setPendingPage(next - 1);
  }

  return (
    <EmbeddablePage embedded={embedded}
      title={decides ? 'Operaciones de facturación' : 'Aprobaciones'}
      titleHelp={
        decides ? undefined : (
          <InfoTip>Acá ves el estado de lo que pediste a Dirección. Podés retirar tus pedidos mientras sigan pendientes.</InfoTip>
        )
      }
      description={decides ? 'Todo lo de facturación que espera tu decisión' : 'El estado de lo que pediste a Dirección.'}
    >
      <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
        <StatCard
          icon={Clock}
          label={
            <>
              Vencen en 7 días
              <InfoTip>Si nadie decide a tiempo el pedido expira y no se ejecuta.</InfoTip>
            </>
          }
          hint="Pedidos sin respuesta"
        >
          <span className="font-heading text-size-28 font-bold leading-tight text-ink">{pendingQuery.isLoading ? '…' : expiringSoon}</span>
        </StatCard>
        <StatCard
          icon={Undo2}
          label={
            <>
              A devolver
              <InfoTip>Reembolsos pendientes de aprobación.</InfoTip>
            </>
          }
          hint="Reembolsos pendientes de aprobación"
        >
          <span className="font-heading text-size-28 font-bold leading-tight text-ink">{pendingQuery.isLoading ? '…' : toReturn ? formatMoney(toReturn) : '—'}</span>
        </StatCard>
      </div>

      <KpiSegmentedGroup label="Estado de los pedidos">
        <KpiFilterChip
          variant="segmented"
          label={pendingLabel}
          count={pendingTotal ?? '–'}
          pressed={!history}
          onClick={() => changeTab('pending')}
        />
        <KpiFilterChip
          variant="segmented"
          label={historyLabel}
          count={historyTotal ?? '–'}
          pressed={history}
          onClick={() => changeTab('history')}
        />
      </KpiSegmentedGroup>

      <TableToolbar
        search={search}
        onSearchChange={setSearch}
        searchLabel={decides ? 'Buscar por alumno' : 'Buscar pedido'}
        searchPlaceholder={decides ? 'Buscar por alumno' : 'Buscar pedido'}
      />

      <DataTable
        pagination={{ page: page + 1, totalPages: totalPages, totalCount: query.data?.totalElements ?? 0 }}
        onPageChange={changePage}
        key={tab}
        columns={columns}
        data={items}
        getRowId={(request) => String(request.id)}
        isLoading={query.isLoading}
        isError={query.isError}
        onRetry={query.refetch}
        errorMessage="No pudimos cargar los pedidos."
        onRowClick={(request) => navigate(detailPath(roleBase, request.id))}
        minWidth={760}
        emptyState={
          <EmptyState
            icon={history || empty.title.startsWith('Nada coincide') ? <ListChecks className="mx-auto size-6 text-ink-faint" /> : <CheckCircle2 className="mx-auto size-6 text-success" />}
            title={empty.title}
            description={empty.description}
          />
        }
      />

      {withdrawing && <WithdrawRequestDialog request={withdrawing} onClose={() => setWithdrawing(null)} />}
    </EmbeddablePage>
  );
}
