import { Hourglass, Info, Landmark, Lock, Receipt, TriangleAlert, Wallet } from 'lucide-react';
import { useCallback, useMemo, useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { DisabledReason } from '@/components/DisabledReason';
import { Notice } from '@/components/Notice';
import { Button } from '@/components/ui/button';
import { Label } from '@/components/ui/label';
import { Tooltip, TooltipContent, TooltipProvider, TooltipTrigger } from '@/components/ui/tooltip';
import { NativeSelect, NativeSelectOption } from '@/components/ui/native-select';
import { Card } from '@/components/Card';
import { EmptyState } from '@/components/EmptyState';
import { LoadErrorState } from '@/components/LoadErrorState';
import { PageContainer } from '@/components/PageContainer';
import { StatCard } from '@/components/StatCard';
import { InfoTip } from '@/components/charts/InfoTip';
import { DataTable } from '@/components/table/DataTable';
import { TableToolbar } from '@/components/table/TableToolbar';
import { countActiveFilters } from '@/components/table/filterState';
import { formatAmount, formatMoney } from '@/lib/utils';
import { formatPercent } from '@/lib/formatNumber';
import { useMyPermissions } from '@/hooks/useMyPermissions';
import { BudgetUsageAlerts } from '@/features/crm/components/BudgetUsageAlerts';
import { BudgetUsageBar, BudgetUsageLegend } from '@/features/crm/components/BudgetUsageBar';
import { CreateBudgetDialog, EditLimitDialog } from '@/features/crm/components/BudgetDialogs';
import { CrmNoAccess } from '@/features/crm/components/CrmNoAccess';
import { useDiscountBudgetFacets, useDiscountBudgets } from '@/features/crm/hooks/useDiscountBudgets';
import { useGridUrlState } from '@/features/crm/hooks/useGridUrlState';
import {
  BUDGET_LINE_LABEL,
  BUDGET_GRID_COLUMNS,
  BUDGET_PAGE_SIZE,
  buildBudgetListParams,
  buildBudgetParams,
  currentPeriod,
  periodKey,
  periodLabel,
  periodOptions,
  periodSubtitle,
  readPeriod,
  sumBudgets,
  toBudgetFacets,
  totalDiscountRateOf,
} from '@/features/crm/lib/budget';
import { totalPagesOf } from '@/features/crm/lib/prospectCrm';
import { useReviewBasePath } from '@/features/enrollment/hooks/useReviewBasePath';

const READ_PERMISSION = 'crm.read_budget';
const MANAGE_PERMISSION = 'crm.manage_budget';
const NO_PARAMS = {};
const CREATE_LOCKED_REASON = 'Los topes los carga Dirección.';
const READ_ONLY_NOTICE = 'Tu rol puede ver el presupuesto pero no cargarlo: los topes los carga Dirección.';

function numberColumn(id, header, accessor, extra = {}) {
  return {
    id,
    header,
    accessorFn: accessor,
    meta: { align: 'right', ...extra },
    cell: ({ row }) => <span className="text-size-13 tabular-nums text-ink">{formatMoney(accessor(row.original))}</span>,
  };
}

function buildColumns({ canManage, basePath, onEdit }) {
  return [
    {
      id: 'line',
      header: 'Partida',
      accessorFn: (budget) => budget.line,
      meta: { cardTitle: true, filterable: true, filterTitle: 'partida', keepOrder: true },
      cell: ({ row }) => <span className="text-size-14 font-semibold text-ink">{BUDGET_LINE_LABEL[row.original.line]}</span>,
    },
    numberColumn('limit', 'Tope', (budget) => budget.limit, {
      filterable: true,
      filterType: 'range',
      rangeKind: 'amount',
      filterTitle: 'tope',
    }),
    numberColumn('reserved', 'Reservado', (budget) => budget.reserved),
    numberColumn('consumed', 'Consumido', (budget) => budget.consumed),
    {
      id: 'exceeded',
      header: 'Por excepción',
      accessorFn: (budget) => budget.exceeded,
      meta: { align: 'right' },
      cell: ({ row }) =>
        Number(row.original.exceeded.amount) > 0 ? (
          <span className="text-size-13 font-bold tabular-nums text-danger">{formatMoney(row.original.exceeded)}</span>
        ) : (
          <span className="text-size-13 text-ink-faint">—</span>
        ),
    },
    {
      id: 'remaining',
      header: 'Saldo',
      accessorFn: (budget) => budget.remaining,
      meta: { align: 'right' },
      cell: ({ row }) => <span className="text-size-13 font-bold tabular-nums text-ink">{formatMoney(row.original.remaining)}</span>,
    },
    {
      id: 'discountRate',
      header: 'Descuento',
      enableSorting: false,
      meta: { align: 'right' },
      cell: ({ row }) => <span className="text-size-13 tabular-nums text-ink">{formatPercent(row.original.discountRate) || '—'}</span>,
    },
    {
      id: 'usage',
      header: 'Uso',
      enableSorting: false,
      meta: { headerClassName: 'w-52', cardBlock: true },
      cell: ({ row }) => <BudgetUsageBar budget={row.original} />,
    },
    {
      id: 'actions',
      header: '',
      enableSorting: false,
      meta: { cardAction: true },
      cell: ({ row }) => (
        <div className="flex flex-wrap items-center gap-2">
          <Button asChild variant="outline" size="sm" className="max-md:h-11">
            <Link to={`${basePath}/crm/presupuesto/${row.original.id}`} aria-label={`Ver movimientos de ${BUDGET_LINE_LABEL[row.original.line]}`}>
              Movimientos
            </Link>
          </Button>
          <DisabledReason reason={canManage ? null : CREATE_LOCKED_REASON}>
            <Button
              type="button"
              variant="outline"
              size="sm"
              className="max-md:h-11"
              disabled={!canManage}
              aria-label={`Editar tope de ${BUDGET_LINE_LABEL[row.original.line]}`}
              onClick={(event) => onEdit(row.original, event.currentTarget)}
            >
              Editar tope
            </Button>
          </DisabledReason>
        </div>
      ),
    },
  ];
}

function CreateBudgetButton({ canManage, className, onClick }) {
  return (
    <TooltipProvider>
      <Tooltip open={canManage ? false : undefined}>
        <TooltipTrigger asChild>
          <Button
            type="button"
            className={className}
            aria-disabled={!canManage || undefined}
            aria-describedby={canManage ? undefined : 'create-budget-locked-reason'}
            onClick={(event) => {
              if (!canManage) {
                event.preventDefault();
                return;
              }
              onClick(event);
            }}
          >
            {!canManage && <Lock aria-hidden="true" />}
            Cargar presupuesto
          </Button>
        </TooltipTrigger>
        {!canManage && <TooltipContent>{CREATE_LOCKED_REASON}</TooltipContent>}
      </Tooltip>
      {!canManage && (
        <span id="create-budget-locked-reason" className="sr-only">
          {CREATE_LOCKED_REASON}
        </span>
      )}
    </TooltipProvider>
  );
}

function Kpis({ totals, ready, isFetching }) {
  const cards = [
    { label: 'Tope total', icon: Landmark, value: totals.limit, hint: `${totals.count} ${totals.count === 1 ? 'partida' : 'partidas'}` },
    { label: 'Consumido', icon: Receipt, value: totals.consumed, hint: `${totals.consumedPercent} % del tope` },
    { label: 'Reservado', icon: Hourglass, value: totals.reserved, hint: 'En ofertas aprobadas', tone: totals.reserved > 0 ? 'text-warning-ink' : 'text-ink' },
    { label: 'Por excepción', icon: TriangleAlert, value: totals.exceeded, hint: 'Fuera del tope, aprobado por Dirección', tone: totals.exceeded > 0 ? 'text-danger' : 'text-ink' },
  ];
  return (
    <div className="grid grid-cols-2 gap-3 lg:grid-cols-4" aria-busy={!ready || isFetching}>
      {cards.map((card) => (
        <StatCard
          key={card.label}
          label={card.label}
          icon={card.icon}
          hint={ready ? card.hint : 'Cargando…'}
          className="w-full max-md:p-3"
        >
          <div className={`font-heading text-size-14 font-bold leading-tight md:text-size-22 ${ready ? (card.tone ?? 'text-ink') : 'text-ink-faint'}`}>
            {ready ? formatAmount(card.value, 'ARS') : '—'}
          </div>
        </StatCard>
      ))}
    </div>
  );
}

export function Presupuesto() {
  const basePath = useReviewBasePath();
  const navigate = useNavigate();
  const { permissionCodes } = useMyPermissions();
  const canRead = permissionCodes?.has(READ_PERMISSION) ?? true;
  const canManage = permissionCodes?.has(MANAGE_PERMISSION) ?? false;
  const [searchParams, setSearchParams] = useSearchParams();
  const current = useMemo(() => currentPeriod(), []);
  const period = readPeriod(searchParams, current);
  const { grid, update } = useGridUrlState(BUDGET_GRID_COLUMNS);
  const [creating, setCreating] = useState(null);
  const [editing, setEditing] = useState(null);

  const knownYears = useDiscountBudgetFacets(NO_PARAMS);
  const periodScope = useMemo(() => ({ years: [period.year], size: BUDGET_PAGE_SIZE }), [period.year]);
  const scope = useDiscountBudgets(periodScope);
  const budgets = useDiscountBudgets(buildBudgetListParams(period, grid, BUDGET_PAGE_SIZE));
  const facets = useDiscountBudgetFacets(buildBudgetParams(period, grid));

  const options = useMemo(
    () => periodOptions(knownYears.data?.year.map((entry) => entry.value), current),
    [knownYears.data, current],
  );
  const years = useMemo(() => [...new Set(options.map((option) => option.year))], [options]);
  const periodItems = useMemo(() => scope.data?.items ?? [], [scope.data]);
  const totals = useMemo(() => sumBudgets(periodItems), [periodItems]);
  const totalDiscountRate = totalDiscountRateOf(periodItems);
  const gridFacets = useMemo(() => toBudgetFacets(facets.data), [facets.data]);
  const openEdit = useCallback((budget, trigger) => setEditing({ budget, trigger }), []);
  const columns = useMemo(() => buildColumns({ canManage, basePath, onEdit: openEdit }), [canManage, basePath, openEdit]);
  const activeFilters = countActiveFilters(grid.columnFilters);
  const isFiltered = Boolean(activeFilters);

  const clearFilters = useCallback(() => update({ columnFilters: [], page: 1 }), [update]);
  const changePeriod = useCallback(
    (event) => {
      const year = event.target.value;
      setSearchParams(
        (previous) => {
          const next = new URLSearchParams(previous);
          next.set('year', year);
          next.delete('page');
          return next;
        },
        { replace: true },
      );
    },
    [setSearchParams],
  );

  const forbidden = !canRead || (budgets.isError && !budgets.data && budgets.error?.status === 403);
  const failed = budgets.isError && !budgets.data && !forbidden;
  const emptyNode = isFiltered ? (
    <EmptyState
      title="Ninguna partida coincide"
      description="Probá con otros filtros."
      action={<Button variant="outline" className="max-md:h-11" onClick={clearFilters}>Limpiar todos los filtros</Button>}
    />
  ) : (
    <EmptyState
      icon={Wallet}
      title="Todavía no hay presupuestos cargados"
      description={canManage ? 'Cargá el tope anual de cada partida.' : 'Cuando Dirección cargue los topes de este año van a aparecer acá.'}
    />
  );

  return (
    <PageContainer
      title="Presupuesto"
      description={
        <>
          {periodSubtitle(period)}{' '}
          <InfoTip label="Cómo funciona el presupuesto">
            Dirección fija un tope anual por partida: becas, promociones de campañas y ofertas individuales. Al aprobar una oferta se reserva su costo estimado; al inscribirse la persona, pasa a consumido. El saldo que sobra no se arrastra al año siguiente.
          </InfoTip>
        </>
      }
      action={
        !forbidden && (
          <div className="flex flex-wrap items-center gap-3 max-md:w-full">
            <div className="flex items-center gap-2">
              <Label htmlFor="budget-period">Período</Label>
              <NativeSelect id="budget-period" className="max-md:[&_select]:h-11" value={periodKey(period)} onChange={changePeriod}>
                {options.map((option) => (
                  <NativeSelectOption key={periodKey(option)} value={periodKey(option)}>{periodLabel(option)}</NativeSelectOption>
                ))}
              </NativeSelect>
            </div>
            <CreateBudgetButton
              canManage={canManage}
              className="h-11 max-md:w-full md:h-10"
              onClick={(event) => setCreating({ trigger: event.currentTarget })}
            />
          </div>
        )
      }
    >
      {forbidden ? (
        <Card className="p-3 md:p-4"><CrmNoAccess /></Card>
      ) : (
        <>
          {!canManage && (
            <Notice tone="accent" icon={Info}>{READ_ONLY_NOTICE}</Notice>
          )}
          <Kpis totals={totals} ready={Boolean(scope.data)} isFetching={scope.isFetching} />
          <BudgetUsageAlerts budgets={periodItems} />
          <section aria-labelledby="budget-by-line" className="flex flex-col gap-3">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <div className="flex flex-wrap items-baseline gap-x-3 gap-y-1">
                <h2 id="budget-by-line" className="font-heading text-size-15 font-bold text-ink">Por partida</h2>
                <p className="text-size-13 text-ink-soft">
                  Descuento total <span className="font-bold tabular-nums text-ink">{formatPercent(totalDiscountRate) || '—'}</span>
                </p>
              </div>
              <BudgetUsageLegend />
            </div>
            <TableToolbar activeFilters={activeFilters} onClearFilters={clearFilters} />
            {failed ? (
              <LoadErrorState bare error={budgets.error} onRetry={budgets.refetch} resource="los presupuestos" />
            ) : (
              <DataTable
                manual
                compact
                className="w-full"
                caption="Presupuesto por partida"
                columns={columns}
                data={budgets.data?.items}
                getRowId={(budget) => String(budget.id)}
                onRowClick={(budget) => navigate(`${basePath}/crm/presupuesto/${budget.id}`)}
                minWidth={980}
                isLoading={budgets.isLoading}
                isFetching={budgets.isFetching && !budgets.isLoading}
                isError={budgets.isError}
                onRetry={budgets.refetch}
                errorMessage="No pudimos cargar los presupuestos"
                columnFilters={grid.columnFilters}
                onColumnFiltersChange={(columnFilters) => update({ columnFilters })}
                sorting={grid.sorting}
                onSortingChange={(sorting) => update({ sorting })}
                facets={gridFacets}
                pagination={{ page: grid.page, totalPages: totalPagesOf(budgets.data), totalCount: budgets.data?.totalElements }}
                onPageChange={(page) => update({ page })}
                emptyState={emptyNode}
                filteredEmptyState={emptyNode}
              />
            )}
          </section>
        </>
      )}
      {creating && (
        <CreateBudgetDialog open onOpenChange={() => setCreating(null)} defaultPeriod={period} years={years} returnFocusTo={creating.trigger} />
      )}
      {editing && (
        <EditLimitDialog
          key={`${editing.budget.id}-${editing.budget.version}`}
          budget={editing.budget}
          open
          onOpenChange={(open) => !open && setEditing(null)}
          returnFocusTo={editing.trigger}
        />
      )}
    </PageContainer>
  );
}
