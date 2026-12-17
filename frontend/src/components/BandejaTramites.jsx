import { useMemo, useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { EmptyState } from '@/components/EmptyState';
import { PageContainer } from '@/components/PageContainer';
import { Card } from '@/components/Card';
import { DataTable } from '@/components/table/DataTable';
import { TableToolbar } from '@/components/table/TableToolbar';
import { countActiveFilters } from '@/components/table/filterState';
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs';
import { ageLabel } from '@/lib/aprobaciones';

export const TRAY_PAGE_SIZE = 25;

function normalizeText(text) {
  return text.normalize('NFD').replace(/[̀-ͯ]/g, '').toLowerCase();
}

function toLocalDay(date) {
  if (!date) return null;
  const month = String(date.getMonth() + 1).padStart(2, '0');
  const day = String(date.getDate()).padStart(2, '0');
  return `${date.getFullYear()}-${month}-${day}`;
}

function buildColumns({ isHistory, getRowPath, getRowTitle, getRowDetail, renderStatus, getDate, dateLabel }) {
  const tab = isHistory ? 'historial' : 'pendientes';
  return [
    {
      id: 'title',
      header: 'Trámite',
      accessorFn: (item) => getRowTitle(item),
      cell: ({ row }) => (
        <Link to={getRowPath(row.original)} className="font-heading text-size-14 font-semibold whitespace-normal text-ink hover:underline">
          {getRowTitle(row.original)}
        </Link>
      ),
    },
    {
      id: 'detail',
      header: 'Detalle',
      enableSorting: false,
      cell: ({ row }) => {
        const detail = getRowDetail?.(row.original, { isHistory });
        return detail ? <div className="text-size-12 whitespace-normal text-ink-faint">{detail}</div> : null;
      },
    },
    {
      id: 'date',
      header: dateLabel,
      accessorFn: (item) => toLocalDay(getDate(item, tab)),
      sortUndefined: 'last',
      meta: {
        filterable: true,
        filterType: 'range',
        rangeKind: 'date',
        filterTitle: dateLabel.toLowerCase(),
      },
      cell: ({ row }) => {
        const date = getDate(row.original, tab);
        if (!date) return <span className="text-size-13 text-ink-faint">—</span>;
        return (
          <div className="text-size-13 text-ink">
            {date.toLocaleDateString('es-AR', {
              day: 'numeric',
              month: 'short',
              year: 'numeric',
            })}
            {!isHistory && <div className="text-size-12 text-ink-faint">{ageLabel(date)}</div>}
          </div>
        );
      },
    },
    {
      id: 'status',
      header: 'Estado',
      enableSorting: false,
      cell: ({ row }) => <div className="flex flex-wrap items-center gap-2">{renderStatus(row.original)}</div>,
    },
  ];
}

export function BandejaTramites({
  title,
  description,
  usePendingList,
  useHistoryList,
  getRowPath,
  getRowTitle,
  getRowDetail,
  renderStatus,
  getSearchText,
  getDate,
  emptyPendingTitle = 'Nada pendiente',
  emptyHistoryTitle = 'Todavía no decidiste nada',
  pendingLabel = 'Pendientes',
  pendingDateLabel = 'Solicitado',
  showHistoryCount = true,
  resource = 'los trámites',
  pendingStatus,
}) {
  const navigate = useNavigate();
  const [searchParams, setSearchParams] = useSearchParams();
  const pendingRequested = pendingStatus !== undefined && searchParams.get('status') === pendingStatus;
  const tab = !pendingRequested && searchParams.get('tab') === 'historial' ? 'historial' : 'pendientes';
  const isHistory = tab === 'historial';
  const search = searchParams.get('q') ?? '';
  const [columnFilters, setColumnFilters] = useState([]);

  function tabChanges(value) {
    if (pendingStatus === undefined) return { tab: value === 'historial' ? 'historial' : '' };
    if (value === 'historial') return { tab: 'historial', status: '' };
    return { tab: '', status: pendingStatus };
  }

  function updateParams(changes) {
    setSearchParams(
      (current) => {
        const next = new URLSearchParams(current);
        Object.entries(changes).forEach(([key, value]) => {
          if (value) {
            next.set(key, value);
          } else {
            next.delete(key);
          }
        });
        return next;
      },
      { replace: true },
    );
  }

  function changeTab(value) {
    setColumnFilters([]);
    updateParams(tabChanges(value));
  }

  const pendingQuery = usePendingList();
  const historyQuery = useHistoryList();
  const activeQuery = isHistory ? historyQuery : pendingQuery;
  const list = useMemo(() => (isHistory ? historyQuery.data : pendingQuery.data) ?? [], [isHistory, historyQuery.data, pendingQuery.data]);

  const filtered = useMemo(() => {
    const term = normalizeText(search);
    return list.filter((item) => normalizeText(getSearchText(item)).includes(term));
  }, [list, search, getSearchText]);

  const columns = useMemo(
    () =>
      buildColumns({
        isHistory,
        getRowPath,
        getRowTitle,
        getRowDetail,
        renderStatus,
        getDate,
        dateLabel: isHistory ? 'Decidido' : pendingDateLabel,
      }),
    [isHistory, getRowPath, getRowTitle, getRowDetail, renderStatus, getDate, pendingDateLabel],
  );

  const emptyTitle = list.length === 0 ? (isHistory ? emptyHistoryTitle : emptyPendingTitle) : 'Nada coincide con la búsqueda';
  const pendingCount = pendingQuery.data ? ` (${pendingQuery.data.length})` : '';
  const historyCount = showHistoryCount && historyQuery.data ? ` (${historyQuery.data.length})` : '';

  return (
    <PageContainer title={title} description={description}>
      <Tabs value={tab} onValueChange={changeTab} className="gap-4">
        <TabsList variant="line" className="self-start">
          <TabsTrigger value="pendientes">
            {pendingLabel}
            {pendingCount}
          </TabsTrigger>
          <TabsTrigger value="historial">Historial{historyCount}</TabsTrigger>
        </TabsList>

        <TabsContent value={tab} className="mt-0 flex flex-col gap-4">
          <TableToolbar
            search={search}
            onSearchChange={(value) => updateParams({ q: value })}
            searchLabel="Buscar trámites"
            searchPlaceholder="Buscar por nombre…"
            activeFilters={countActiveFilters(columnFilters)}
            onClearFilters={() => setColumnFilters([])}
          />

          <Card className="overflow-hidden">
            <DataTable
              key={tab}
              columns={columns}
              data={filtered}
              getRowId={(item) => String(item.id)}
              isLoading={activeQuery.isLoading}
              isError={activeQuery.isError}
              onRetry={activeQuery.refetch}
              errorMessage={`No pudimos cargar ${resource}.`}
              onRowClick={(item) => navigate(getRowPath(item))}
              initialSorting={[{ id: 'date', desc: isHistory }]}
              columnFilters={columnFilters}
              onColumnFiltersChange={setColumnFilters}
              pageSize={TRAY_PAGE_SIZE}
              minWidth={720}
              emptyState={<EmptyState title={emptyTitle} className="py-6" />}
            />
          </Card>
        </TabsContent>
      </Tabs>
    </PageContainer>
  );
}
