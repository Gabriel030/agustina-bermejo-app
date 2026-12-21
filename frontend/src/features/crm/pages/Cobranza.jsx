import { useCallback, useMemo, useState } from 'react';
import { CircleCheck } from 'lucide-react';
import { EmptyState } from '@/components/EmptyState';
import { InfoTip } from '@/components/InfoTip';
import { LoadErrorState } from '@/components/LoadErrorState';
import { PageContainer } from '@/components/PageContainer';
import { ReadOnlyNotice } from '@/components/ReadOnlyNotice';
import { StatusPill } from '@/components/StatusPill';
import { DataTable } from '@/components/table/DataTable';
import { TableToolbar } from '@/components/table/TableToolbar';
import { countActiveFilters } from '@/components/table/filterState';
import { CollectionCasePanel } from '@/features/crm/components/CollectionCasePanel';
import { useCollectionAccess } from '@/features/crm/hooks/useCollectionAccess';
import { useCollectionCases, useCollectionFacets } from '@/features/crm/hooks/useCollectionCases';
import { useGridUrlState } from '@/features/crm/hooks/useGridUrlState';
import { COLLECTION_GRID_COLUMNS, COLLECTION_PAGE_SIZE, buildCollectionListParams, buildCollectionParams, effectiveCollectionSorting, toCollectionFacets } from '@/features/crm/lib/collectionGrid';
import { PROMISE_STATE_LABEL, PROMISE_STATE_TONE, overdueDaysTone } from '@/features/crm/lib/collectionCase';
import { daysSince, formatDayMonth, isPastDay, relativeDays, totalPagesOf } from '@/features/crm/lib/prospectCrm';

function NextTaskCell({ item }) {
  if (!item.nextTaskDueDate) return <span className="text-size-13 text-ink-faint">Sin tarea</span>;
  if (isPastDay(item.nextTaskDueDate)) {
    return <StatusPill tone="danger" icon={null}>Vencida · {formatDayMonth(item.nextTaskDueDate)}</StatusPill>;
  }
  if (daysSince(item.nextTaskDueDate) === 0) return <StatusPill tone="warning" icon={null}>Hoy</StatusPill>;
  return <span className="text-size-13 text-ink-faint">{formatDayMonth(item.nextTaskDueDate)}</span>;
}

function buildColumns() {
  return [
    {
      id: 'name',
      header: 'Deudor',
      accessorFn: (item) => item.studentName,
      meta: { stickyStart: true, cardTitle: true, headerClassName: 'min-w-[180px]' },
      cell: ({ row }) => <span className="text-size-14 font-semibold text-ink">{row.original.studentName}</span>,
    },
    {
      id: 'days',
      header: 'Mora (días)',
      accessorFn: (item) => item.oldestDaysOverdue,
      meta: { filterable: true, filterType: 'range', rangeKind: 'days', filterTitle: 'días de mora', align: 'right' },
      cell: ({ row }) => (
        <StatusPill tone={overdueDaysTone(row.original.oldestDaysOverdue)} icon={null}>
          {`${row.original.oldestDaysOverdue} días`}
        </StatusPill>
      ),
    },
    {
      id: 'promise',
      header: 'Promesa de pago',
      accessorFn: (item) => PROMISE_STATE_LABEL[item.promiseState],
      meta: { filterable: true, filterTitle: 'promesa de pago', keepOrder: true },
      cell: ({ row }) => (
        <StatusPill tone={PROMISE_STATE_TONE[row.original.promiseState]}>{PROMISE_STATE_LABEL[row.original.promiseState]}</StatusPill>
      ),
    },
    {
      id: 'assignee',
      header: 'Responsable',
      accessorFn: (item) => item.assigneeName ?? 'Sin asignar',
      meta: { filterable: true, filterTitle: 'responsable' },
      cell: ({ row }) =>
        row.original.assigneeName ? (
          <span className="text-size-13 text-ink">{row.original.assigneeName}</span>
        ) : (
          <span className="text-size-13 text-ink-faint">Sin asignar</span>
        ),
    },
    {
      id: 'lastContact',
      header: 'Último contacto',
      accessorFn: (item) => item.lastContactDate,
      meta: { filterable: true, filterTitle: 'último contacto', keepOrder: true },
      cell: ({ row }) =>
        row.original.lastContactDate ? (
          <span className="text-size-13 text-ink">{relativeDays(row.original.lastContactDate)}</span>
        ) : (
          <span className="text-size-13 text-ink-faint">Sin contacto</span>
        ),
    },
    {
      id: 'nextTask',
      header: 'Próxima tarea',
      accessorFn: (item) => item.nextTaskDueDate,
      meta: { filterable: true, filterTitle: 'próxima tarea', keepOrder: true },
      cell: ({ row }) => <NextTaskCell item={row.original} />,
    },
  ];
}

export function Cobranza() {
  const access = useCollectionAccess();
  const { grid, update } = useGridUrlState(COLLECTION_GRID_COLUMNS);
  const cases = useCollectionCases(buildCollectionListParams(grid, COLLECTION_PAGE_SIZE));
  const facets = useCollectionFacets(buildCollectionParams(grid));
  const [selected, setSelected] = useState(null);
  const columns = useMemo(() => buildColumns(), []);
  const gridFacets = useMemo(() => toCollectionFacets(facets.data), [facets.data]);
  const activeFilters = countActiveFilters(grid.columnFilters);
  const isFiltered = Boolean(grid.search.trim() || activeFilters);

  const changeSearch = useCallback((value) => update({ search: value, page: 1 }), [update]);
  const clearFilters = useCallback(() => update({ columnFilters: [], search: '', page: 1 }), [update]);

  const forbidden = cases.isError && !cases.data && cases.error?.status === 403;
  const failed = cases.isError && !cases.data && !forbidden;
  const emptyNode = isFiltered ? (
    <EmptyState
      variant="filtered"
      title="Ningún deudor coincide"
      description="Probá con otros filtros o borrá la búsqueda."
      onClearFilters={clearFilters}
    />
  ) : (
    <EmptyState
      icon={CircleCheck}
      title="No hay alumnos con cuotas vencidas"
      description="Cuando una cuota venza sin pagarse, el alumno aparece acá."
    />
  );

  return (
    <PageContainer
      title="Cobranza"
      description="Seguimiento de alumnos con cuotas vencidas"
      titleHelp={
        <InfoTip label="Cómo funciona la cobranza">
          La lista sale de Facturación. Acá se registran contactos y promesas de pago. El CRM no modifica la deuda, no calcula recargos ni condona; una quita se propone en Facturación.
        </InfoTip>
      }
    >
      <div className="flex flex-col gap-3">
        <TableToolbar
          search={grid.search}
          onSearchChange={changeSearch}
          searchLabel="Buscar por deudor"
          searchPlaceholder="Buscar por deudor"
          activeFilters={activeFilters}
          onClearFilters={clearFilters}
        />
        {!access.canManage && (
          <ReadOnlyNotice>Tu rol puede ver la cobranza pero no registrar contactos ni promesas. Para cambiarlo pedile acceso a un Director.</ReadOnlyNotice>
        )}
        {forbidden && (
          <EmptyState variant="forbidden" title="No tenés acceso a la cobranza" description="Pedile a un Director que te habilite la lista de morosos." />
        )}
        {failed && <LoadErrorState bare error={cases.error} onRetry={cases.refetch} resource="la cobranza" />}
        {!forbidden && !failed && (
          <DataTable
            manual
            compact
            className="w-full"
            columns={columns}
            data={cases.data?.items}
            getRowId={(item) => String(item.studentId)}
            minWidth={900}
            caption="Cobranza"
            isLoading={cases.isLoading}
            isFetching={cases.isFetching && !cases.isLoading}
            isError={cases.isError}
            onRetry={cases.refetch}
            errorMessage="No pudimos cargar la cobranza"
            columnFilters={grid.columnFilters}
            onColumnFiltersChange={(columnFilters) => update({ columnFilters, page: 1 })}
            sorting={effectiveCollectionSorting(grid.sorting)}
            onSortingChange={(sorting) => update({ sorting })}
            facets={gridFacets}
            pagination={{ page: grid.page, totalPages: totalPagesOf(cases.data), totalCount: cases.data?.totalElements }}
            onPageChange={(page) => update({ page })}
            onRowClick={(item) => setSelected({ studentId: item.studentId, studentName: item.studentName })}
            emptyState={emptyNode}
            filteredEmptyState={emptyNode}
          />
        )}
      </div>
      <CollectionCasePanel
        studentId={selected?.studentId ?? null}
        studentName={selected?.studentName ?? ''}
        assignees={access.assignees}
        canManage={access.canManage}
        canReassign={access.canReassign}
        onClose={() => setSelected(null)}
      />
    </PageContainer>
  );
}
