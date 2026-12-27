import { useMemo, useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { EmptyState } from '@/components/EmptyState';
import { EmbeddablePage } from '@/components/EmbeddablePage';
import { DataTable } from '@/components/table/DataTable';
import { TableToolbar } from '@/components/table/TableToolbar';
import { countActiveFilters } from '@/components/table/filterState';
import { KpiFilterChip } from '@/components/KpiFilterChip';
import { KpiSegmentedGroup } from '@/components/KpiSegmentedGroup';
import { ageLabel } from '@/lib/aprobaciones';
import { STANDARD_PAGE_SIZE } from '@/lib/pagination';

export const TRAY_PAGE_SIZE = STANDARD_PAGE_SIZE;

function normalizeText(text) {
  return text.normalize('NFD').replace(/[̀-ͯ]/g, '').toLowerCase();
}

function toLocalDay(date) {
  if (!date) return null;
  const month = String(date.getMonth() + 1).padStart(2, '0');
  const day = String(date.getDate()).padStart(2, '0');
  return `${date.getFullYear()}-${month}-${day}`;
}

function buildColumns({ isHistory, getRowPath, getRowTitle, getRowDetail, renderStatus, renderRowActions, getDate, dateLabel }) {
  const tab = isHistory ? 'historial' : 'pendientes';
  const columns = [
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
  if (renderRowActions && !isHistory) {
    columns.push({
      id: 'decision',
      header: '',
      enableSorting: false,
      meta: { cardAction: true },
      cell: ({ row }) => renderRowActions(row.original),
    });
  }
  return columns;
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
  renderRowActions,
  getSearchText,
  getDate,
  emptyPendingTitle = 'Nada pendiente',
  emptyHistoryTitle = 'Todavía no decidiste nada',
  pendingLabel = 'Pendientes',
  pendingDateLabel = 'Solicitado',
  showHistoryCount = true,
  resource = 'los trámites',
  pendingStatus,
  embedded = false,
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
        renderRowActions,
        getDate,
        dateLabel: isHistory ? 'Decidido' : pendingDateLabel,
      }),
    [isHistory, getRowPath, getRowTitle, getRowDetail, renderStatus, renderRowActions, getDate, pendingDateLabel],
  );

  const emptyTitle = list.length === 0 ? (isHistory ? emptyHistoryTitle : emptyPendingTitle) : 'Nada coincide con la búsqueda';
  const pendingCount = pendingQuery.data?.length;
  const historyCount = showHistoryCount ? historyQuery.data?.length : undefined;

  return (
    <EmbeddablePage embedded={embedded} title={title} description={description}>
      <KpiSegmentedGroup label="Filtrar por estado">
        <KpiFilterChip variant="segmented" label={pendingLabel} count={pendingCount} pressed={!isHistory} onClick={() => changeTab('pendientes')} />
        <KpiFilterChip variant="segmented" label="Historial" count={historyCount} pressed={isHistory} onClick={() => changeTab('historial')} />
      </KpiSegmentedGroup>

      <TableToolbar
        search={search}
        onSearchChange={(value) => updateParams({ q: value })}
        searchLabel="Buscar trámites"
        searchPlaceholder="Buscar por nombre…"
        activeFilters={countActiveFilters(columnFilters)}
        onClearFilters={() => setColumnFilters([])}
      />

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
    </EmbeddablePage>
  );
}
