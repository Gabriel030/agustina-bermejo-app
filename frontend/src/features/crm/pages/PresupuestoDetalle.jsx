import { Receipt } from 'lucide-react';
import { useCallback, useMemo, useState } from 'react';
import { useParams } from 'react-router-dom';
import { DisabledReason } from '@/components/DisabledReason';
import { ReadOnlyNotice } from '@/components/ReadOnlyNotice';
import { Button } from '@/components/ui/button';
import { Card } from '@/components/Card';
import { EmptyState } from '@/components/EmptyState';
import { LoadErrorState } from '@/components/LoadErrorState';
import { PageContainer } from '@/components/PageContainer';
import { Skeleton } from '@/components/Skeleton';
import { StatCard } from '@/components/StatCard';
import { StatusPill } from '@/components/StatusPill';
import { DataTable } from '@/components/table/DataTable';
import { TableToolbar } from '@/components/table/TableToolbar';
import { countActiveFilters } from '@/components/table/filterState';
import { formatearFechaHora } from '@/lib/avisos';
import { formatMoney } from '@/lib/utils';
import { useMyPermissions } from '@/hooks/useMyPermissions';
import { BudgetUsageBar, BudgetUsageLegend } from '@/features/crm/components/BudgetUsageBar';
import { EditLimitDialog } from '@/features/crm/components/BudgetDialogs';
import { CrmNoAccess } from '@/features/crm/components/CrmNoAccess';
import { useBudgetEntries, useBudgetEntryFacets, useDiscountBudget } from '@/features/crm/hooks/useDiscountBudgets';
import { useGridUrlState } from '@/features/crm/hooks/useGridUrlState';
import {
  BUDGET_CATEGORY_LABEL,
  ENTRY_GRID_COLUMNS,
  ENTRY_PAGE_SIZE,
  ENTRY_TYPE_LABEL,
  ENTRY_TYPE_TONE,
  buildEntryListParams,
  buildEntryParams,
  periodLabel,
  toEntryFacets,
} from '@/features/crm/lib/budget';
import { totalPagesOf } from '@/features/crm/lib/prospectCrm';

const MANAGE_PERMISSION = 'crm.manage_budget';
const EDIT_LOCKED_REASON = 'Los topes los carga Dirección.';

function buildColumns() {
  return [
    {
      id: 'type',
      header: 'Movimiento',
      accessorFn: (entry) => entry.type,
      meta: { cardTitle: true, filterable: true, filterTitle: 'movimiento', keepOrder: true },
      cell: ({ row }) => <StatusPill tone={ENTRY_TYPE_TONE[row.original.type]}>{ENTRY_TYPE_LABEL[row.original.type]}</StatusPill>,
    },
    {
      id: 'amount',
      header: 'Monto',
      accessorFn: (entry) => entry.amount,
      meta: { align: 'right' },
      cell: ({ row }) => <span className="text-size-13 font-semibold tabular-nums text-ink">{formatMoney(row.original.amount)}</span>,
    },
    {
      id: 'exception',
      header: 'Excepción',
      accessorFn: (entry) => entry.exception,
      meta: { filterable: true, filterTitle: 'excepción', keepOrder: true },
      cell: ({ row }) =>
        row.original.exception ? <StatusPill tone="danger">Por excepción</StatusPill> : <span className="text-size-13 text-ink-soft">Dentro del tope</span>,
    },
    {
      id: 'reason',
      header: 'Motivo',
      enableSorting: false,
      accessorFn: (entry) => entry.reason,
      meta: { filterable: true, filterType: 'text', filterTitle: 'motivo', headerClassName: 'min-w-[220px]' },
      cell: ({ row }) => <span className="whitespace-normal text-size-13 text-ink">{row.original.reason}</span>,
    },
    {
      id: 'createdAt',
      header: 'Fecha',
      accessorFn: (entry) => entry.createdAt,
      meta: { filterable: true, filterType: 'range', rangeKind: 'date', filterTitle: 'fecha' },
      cell: ({ row }) => <span className="text-size-13 text-ink">{formatearFechaHora(row.original.createdAt)}</span>,
    },
    {
      id: 'createdByName',
      header: 'Por',
      enableSorting: false,
      accessorFn: (entry) => entry.createdByName,
      cell: ({ row }) => <span className="text-size-13 text-ink-soft">{row.original.createdByName}</span>,
    },
  ];
}

function Summary({ budget }) {
  const cards = [
    { label: 'Tope', value: formatMoney(budget.limit) },
    { label: 'Reservado', value: formatMoney(budget.reserved) },
    { label: 'Consumido', value: formatMoney(budget.consumed) },
    { label: 'Saldo', value: formatMoney(budget.remaining) },
  ];
  return (
    <div className="flex flex-col gap-3">
      <div className="grid grid-cols-2 gap-3 lg:grid-cols-4">
        {cards.map((card) => (
          <StatCard key={card.label} label={card.label} className="max-md:p-3">
            <div className="font-heading text-size-14 font-bold leading-tight text-ink md:text-size-22">{card.value}</div>
          </StatCard>
        ))}
      </div>
      <Card className="flex flex-col gap-2 p-3 md:p-4">
        <BudgetUsageBar budget={budget} />
        <BudgetUsageLegend />
        {Number(budget.exceeded.amount) > 0 && (
          <p className="text-size-13 font-semibold text-danger">Por excepción, fuera del tope: {formatMoney(budget.exceeded)}</p>
        )}
      </Card>
    </div>
  );
}

export function PresupuestoDetalle() {
  const { budgetId } = useParams();
  const { permissionCodes } = useMyPermissions();
  const canManage = permissionCodes?.has(MANAGE_PERMISSION) ?? false;
  const { grid, update } = useGridUrlState(ENTRY_GRID_COLUMNS);
  const [editing, setEditing] = useState(null);
  const budget = useDiscountBudget(budgetId);
  const entries = useBudgetEntries(budgetId, buildEntryListParams(grid, ENTRY_PAGE_SIZE));
  const facets = useBudgetEntryFacets(budgetId, buildEntryParams(grid));

  const columns = useMemo(() => buildColumns(), []);
  const gridFacets = useMemo(() => toEntryFacets(facets.data), [facets.data]);
  const activeFilters = countActiveFilters(grid.columnFilters);
  const isFiltered = Boolean(activeFilters);
  const clearFilters = useCallback(() => update({ columnFilters: [], page: 1 }), [update]);

  const forbidden = [budget, entries].some((query) => query.isError && !query.data && query.error?.status === 403);
  const missing = budget.isError && budget.error?.status === 404;
  const title = budget.data ? `${BUDGET_CATEGORY_LABEL[budget.data.category]} · ${periodLabel(budget.data)}` : 'Presupuesto';
  const emptyNode = isFiltered ? (
    <EmptyState
      title="Ningún movimiento coincide"
      description="Probá con otros filtros."
      action={<Button variant="outline" className="max-md:h-11" onClick={clearFilters}>Limpiar todos los filtros</Button>}
    />
  ) : (
    <EmptyState icon={Receipt} title="Todavía no hay movimientos" description="Las reservas, los consumos y las liberaciones de este presupuesto aparecen acá." />
  );

  let body;
  if (forbidden) {
    body = <Card className="p-3 md:p-4"><CrmNoAccess /></Card>;
  } else if (missing) {
    body = (
      <Card className="p-3 md:p-4">
        <EmptyState title="No encontramos este presupuesto" description="Puede que se haya cargado en otro período. Volvé al listado para buscarlo." />
      </Card>
    );
  } else if (budget.isError && !budget.data) {
    body = <LoadErrorState error={budget.error} onRetry={budget.refetch} resource="el presupuesto" />;
  } else {
    body = (
      <>
        {!canManage && (
          <ReadOnlyNotice>Tu rol puede ver este presupuesto pero no modificarlo. Los botones de acción están deshabilitados; pedí acceso a un ADMIN.</ReadOnlyNotice>
        )}
        {budget.data ? <Summary budget={budget.data} /> : <Skeleton className="h-40 w-full" />}
        <Card className="flex flex-col gap-3 p-3 md:p-4">
          <h2 className="font-heading text-size-15 font-bold text-ink">Movimientos</h2>
          <TableToolbar activeFilters={activeFilters} onClearFilters={clearFilters} />
          {entries.isError && !entries.data ? (
            <LoadErrorState bare error={entries.error} onRetry={entries.refetch} resource="los movimientos" />
          ) : (
            <DataTable
              manual
              compact
              className="w-full"
              caption="Movimientos del presupuesto"
              columns={columns}
              data={entries.data?.items}
              getRowId={(entry) => String(entry.id)}
              minWidth={860}
              isLoading={entries.isLoading}
              isFetching={entries.isFetching && !entries.isLoading}
              isError={entries.isError}
              onRetry={entries.refetch}
              errorMessage="No pudimos cargar los movimientos"
              columnFilters={grid.columnFilters}
              onColumnFiltersChange={(columnFilters) => update({ columnFilters })}
              sorting={grid.sorting}
              onSortingChange={(sorting) => update({ sorting })}
              facets={gridFacets}
              pagination={{ page: grid.page, totalPages: totalPagesOf(entries.data), totalCount: entries.data?.totalElements }}
              onPageChange={(page) => update({ page })}
              emptyState={emptyNode}
              filteredEmptyState={emptyNode}
            />
          )}
        </Card>
      </>
    );
  }

  return (
    <PageContainer
      title={title}
      description="Cómo se usó el tope de este trimestre"
      action={
        budget.data && !forbidden && (
          <DisabledReason reason={canManage ? null : EDIT_LOCKED_REASON}>
            <Button
              type="button"
              className="max-md:h-11"
              disabled={!canManage}
              onClick={(event) => setEditing({ trigger: event.currentTarget })}
            >
              Editar tope
            </Button>
          </DisabledReason>
        )
      }
    >
      {body}
      {editing && budget.data && (
        <EditLimitDialog key={budget.data.version} budget={budget.data} open onOpenChange={() => setEditing(null)} returnFocusTo={editing.trigger} />
      )}
    </PageContainer>
  );
}
