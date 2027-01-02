import { useEffect, useMemo, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { AlertCircle, X } from 'lucide-react';
import { toast } from '@/components/ui/toast-store';
import { Card } from '@/components/Card';
import { MonthPicker } from '@/features/billing/components/MonthPicker';
import { PageContainer } from '@/components/PageContainer';
import { StatusPill } from '@/components/StatusPill';
import { EmptyState } from '@/components/EmptyState';
import { Skeleton } from '@/components/Skeleton';
import { Button } from '@/components/ui/button';
import { Label } from '@/components/ui/label';
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select';
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs';
import { useCourses, usePrograms } from '@/features/academic-structure';
import { DataTable } from '@/components/table/DataTable';
import { TableToolbar } from '@/components/table/TableToolbar';
import { DEBTORS_PAGE_SIZE, useDebtors, useFinancialDashboard, useFirstBillingMonth } from '@/features/billing/hooks/useFinancialDashboard';
import { FEE_TYPE_LABELS } from '@/lib/billing';
import { formatMoney } from '@/lib/utils';
import { DEFAULT_RANGE, RANGE_OPTIONS, currentMonth, formatLongMonth, rangeFor, shiftMonth } from './dashboardMetrics';
import { COLLECTIONS_BAR_PANELS, DASHBOARD_TABS, FINANCIAL_PANELS } from './financialPanels';
import { CollectionsBarPanel } from './CollectionsBarPanel';
import { MonthKpis, TodayKpis } from './KpiBlocks';
import { ALL_SCOPE, OfferCombobox } from './OfferCombobox';
import { MetricPanel } from './MetricPanel';
import { SnapshotDonutPanel } from './SnapshotDonutPanel';
import { ProjectionTab } from './projection/ProjectionTab';
import { useCan } from '@/hooks/useCan';
import { useActiveRole } from '@/hooks/useActiveRole';
import { useMyPermissions } from '@/hooks/useMyPermissions';
import { isScreenGranted } from '@/routes/permissionGating';

const ALL_TYPES = 'ALL';
const INVOICE_TYPE_OPTIONS = [
  { value: ALL_TYPES, label: 'Todos los tipos' },
  ...Object.entries(FEE_TYPE_LABELS).map(([value, label]) => ({ value, label })),
];

function FilterSelect({ id, label, value, onChange, options, disabled = false }) {
  return (
    <div className="flex min-w-0 flex-col gap-1.5">
      <Label htmlFor={id} className="text-size-11 font-bold uppercase tracking-wide text-ink-faint">
        {label}
      </Label>
      <Select value={value} onValueChange={onChange} disabled={disabled}>
        <SelectTrigger id={id} className="h-10 w-full">
          <SelectValue />
        </SelectTrigger>
        <SelectContent position="popper" className="bg-dialog-bg">
          {options.map((option) => (
            <SelectItem key={option.value} value={option.value}>
              {option.label}
            </SelectItem>
          ))}
        </SelectContent>
      </Select>
    </div>
  );
}

function ScopeChip({ label, onClear }) {
  return (
    <div className="inline-flex min-w-0 max-w-full items-center self-start rounded-full border border-border bg-surface pl-3 text-sm text-ink">
      <span className="truncate">{label}</span>
      <Button
        type="button"
        variant="subtle"
        size="icon"
        aria-label="Quitar filtro de oferta"
        onClick={onClear}
        className="-my-1.5 flex size-11 rounded-none border-0 text-ink-soft transition-none hover:text-ink focus-visible:ring-0 focus-visible:outline-2 focus-visible:outline-solid focus-visible:outline-offset-2 focus-visible:outline-(--focus-ring) active:not-aria-[haspopup]:translate-y-0"
      >
        <X className="size-4" />
      </Button>
    </div>
  );
}

const SORT_BY_COLUMN = { totalDebt: 'DEBT_AMOUNT', debtAgeDays: 'DEBT_AGE' };

const DEBTOR_COLUMNS = [
  {
    id: 'fullName',
    header: 'Alumno',
    accessorFn: (row) => row.fullName,
    enableSorting: false,
    cell: ({ row }) => <span className="font-medium text-ink">{row.original.fullName}</span>,
  },
  {
    id: 'dni',
    header: 'DNI',
    accessorFn: (row) => row.dni,
    enableSorting: false,
    cell: ({ row }) => <span className="text-ink-soft">{row.original.dni}</span>,
  },
  {
    id: 'enrollmentName',
    header: 'Inscripción',
    accessorFn: (row) => row.enrollmentName,
    enableSorting: false,
    cell: ({ row }) => <span className="text-ink-soft">{row.original.enrollmentName}</span>,
  },
  {
    id: 'totalDebt',
    header: 'Deuda',
    accessorFn: (row) => Number(row.totalDebt.amount),
    cell: ({ row }) => <span className="font-semibold text-danger">{formatMoney(row.original.totalDebt) || '—'}</span>,
    meta: { align: 'right' },
  },
  {
    id: 'debtAgeDays',
    header: 'Vencida hace',
    accessorFn: (row) => row.debtAgeDays,
    cell: ({ row }) => (
      <span className="text-ink-soft">
        {row.original.debtAgeDays === 0 ? 'Hoy' : `${row.original.debtAgeDays} día${row.original.debtAgeDays !== 1 ? 's' : ''}`}
      </span>
    ),
    meta: { align: 'right' },
  },
];

function DebtorsSection() {
  const navigate = useNavigate();
  const [sortBy, setSortBy] = useState('DEBT_AGE');
  const [page, setPage] = useState(0);
  const [search, setSearch] = useState('');
  const { data, isLoading, isFetching, isError, refetch } = useDebtors({ sortBy, page, search: search.trim() });
  const totalPages = Math.max(1, Math.ceil((data?.totalElements ?? 0) / DEBTORS_PAGE_SIZE));
  const sortedColumn = Object.entries(SORT_BY_COLUMN).find(([, value]) => value === sortBy)?.[0];

  function changeSorting(updater) {
    const next = typeof updater === 'function' ? updater(sortedColumn ? [{ id: sortedColumn, desc: true }] : []) : updater;
    setSortBy(SORT_BY_COLUMN[next[0]?.id] ?? 'DEBT_AGE');
    setPage(0);
  }

  function changeSearch(value) {
    setSearch(value);
    setPage(0);
  }

  return (
    <section className="flex flex-col gap-3" aria-label="Alumnos con deuda vencida">
      <div className="flex items-center gap-2">
        <AlertCircle className="size-4 text-danger" />
        <h2 className="font-heading text-size-14-5 font-semibold text-ink">Alumnos con deuda vencida</h2>
        <span className="text-xs text-ink-soft">· todas las monedas</span>
      </div>
      <TableToolbar search={search} onSearchChange={changeSearch} searchLabel="Buscar alumno con deuda" searchPlaceholder="Buscar por nombre o DNI…" />
      <DataTable
        manual
        columns={DEBTOR_COLUMNS}
        data={data?.items}
        getRowId={(row) => `${row.studentId}-${row.totalDebt.currency}`}
        isLoading={isLoading}
        isFetching={isFetching && !isLoading}
        isError={isError}
        onRetry={() => refetch()}
        errorMessage="No se pudo cargar"
        emptyState={search.trim() ? <EmptyState variant="filtered" title="Ningún alumno coincide con la búsqueda" className="py-10" /> : <EmptyState title="Sin alumnos con deuda vencida" className="py-10" />}
        minWidth={640}
        caption="Alumnos con deuda vencida"
        sorting={sortedColumn ? [{ id: sortedColumn, desc: true }] : []}
        onSortingChange={changeSorting}
        pagination={{ page: page + 1, totalPages, totalCount: data?.totalElements }}
        onPageChange={(next) => setPage(next - 1)}
        onRowClick={(row) => navigate(`/alumnos/${row.studentId}?view=financiero`)}
      />
    </section>
  );
}

export function FinancialDashboardPage() {
  const dashboard = useFinancialDashboard();
  const readsDebtors = useCan('billing.read_debtors');
  const { roleBase } = useActiveRole();
  const { permissionCodes } = useMyPermissions();
  const linksSchoolYears = isScreenGranted(roleBase, 'financiero/anios-lectivos', permissionCodes);
  const [range, setRange] = useState(DEFAULT_RANGE);
  const [invoiceType, setInvoiceType] = useState(ALL_TYPES);
  const [scope, setScope] = useState(ALL_SCOPE);
  const programs = usePrograms();
  const courses = useCourses();
  const offersFailed = programs.isError || courses.isError;
  useEffect(() => {
    if (offersFailed) toast.error('No se pudieron cargar las carreras y cursos');
  }, [offersFailed]);
  const [pickedCurrency, setPickedCurrency] = useState(null);
  const [pickedMonth, setPickedMonth] = useState(null);

  const currencies = (dashboard.data?.totalsByCurrency ?? []).map((totals) => totals.totalDebt?.currency).filter(Boolean);
  const currency = pickedCurrency ?? currencies[0];
  const currencyPending = dashboard.isPending;
  const metricCurrency = currencyPending ? undefined : currency;
  const { from: rangeFrom, to } = rangeFor(range);
  const firstMonth = useFirstBillingMonth();
  const earliestMonth = firstMonth.data?.month ?? undefined;
  const noBilling = firstMonth.isSuccess && !firstMonth.data?.month;
  const month = pickedMonth ?? to;
  const extendedRange = pickedMonth !== null && pickedMonth <= rangeFrom;
  const beforeVisibleRange = pickedMonth !== null && pickedMonth < rangeFrom;
  const from = extendedRange ? shiftMonth(pickedMonth, -1) : rangeFrom;
  const [scopeKind, scopeId] = scope.split(':');
  const offerName = (scopeKind === 'program' ? programs.data : courses.data)?.find((offer) => String(offer.id) === scopeId)?.name;
  const programNames = useMemo(() => new Map((programs.data ?? []).map((program) => [String(program.id), program.name])), [programs.data]);
  const scopeLabel = scope === ALL_SCOPE ? null : `${scopeKind === 'program' ? 'Carrera' : 'Curso'}: ${offerName ?? '…'}`;
  const filters = {
    from,
    to,
    currency: metricCurrency,
    currencyPending,
    invoiceType: invoiceType === ALL_TYPES ? undefined : invoiceType,
    programId: scopeKind === 'program' ? scopeId : undefined,
    courseId: scopeKind === 'course' ? scopeId : undefined,
  };
  const activeFilters = [range !== DEFAULT_RANGE, invoiceType !== ALL_TYPES, scope !== ALL_SCOPE].filter(Boolean).length;

  const toolbar = (
    <Card className="grid grid-cols-1 gap-4 p-4 sm:grid-cols-2 lg:grid-cols-5">
      <div className="flex min-w-0 flex-col gap-1.5">
        <Label className="text-size-11 font-bold uppercase tracking-wide text-ink-faint">Mes</Label>
        <MonthPicker
          value={month}
          onChange={setPickedMonth}
          minMonth={earliestMonth}
          maxMonth={currentMonth()}
          disabled={noBilling}
          disabledReason="Todavía no hay facturación emitida"
          className="w-full"
        />
      </div>
      <FilterSelect
        id="currency"
        label="Moneda"
        value={currency ?? ''}
        onChange={setPickedCurrency}
        options={currencies.map((value) => ({ value, label: value }))}
        disabled={currencies.length < 2}
      />
      <FilterSelect id="range" label="Período" value={range} onChange={setRange} options={RANGE_OPTIONS} />
      <FilterSelect id="invoice-type" label="Tipo de factura" value={invoiceType} onChange={setInvoiceType} options={INVOICE_TYPE_OPTIONS} />
      <OfferCombobox value={scope} onChange={setScope} programs={programs} courses={courses} selectedName={offerName} />
      {activeFilters > 0 && (
        <Button
          variant="ghost"
          size="sm"
          className="self-start sm:col-span-2 lg:col-span-5"
          onClick={() => {
            setRange(DEFAULT_RANGE);
            setInvoiceType(ALL_TYPES);
            setScope(ALL_SCOPE);
          }}
        >
          Quitar filtros
        </Button>
      )}
    </Card>
  );

  return (
    <PageContainer title="Financiero" description="Cobranza y emisión del instituto." className="gap-8">
      {toolbar}
      {scopeLabel && <ScopeChip label={scopeLabel} onClear={() => setScope(ALL_SCOPE)} />}
      <MonthKpis filters={filters} month={month} />
      <TodayKpis currency={currency} dashboard={dashboard} />

      {beforeVisibleRange && (
        <StatusPill tone="warning" className="self-start">
          Rango ampliado para incluir {formatLongMonth(pickedMonth)}
        </StatusPill>
      )}

      <Tabs defaultValue={DASHBOARD_TABS[0].value}>
        <TabsList variant="line">
          {DASHBOARD_TABS.map((tab) => (
            <TabsTrigger key={tab.value} value={tab.value} className="px-3">
              {tab.label}
            </TabsTrigger>
          ))}
        </TabsList>
        {DASHBOARD_TABS.map((tab) => (
          <TabsContent key={tab.value} value={tab.value} className="mt-6">
            {tab.value === 'PROJECTION' && <ProjectionTab filters={filters} />}
            {tab.value === 'COLLECTIONS' && (
              <div className="mb-6 grid grid-cols-1 gap-6 xl:grid-cols-2">
                {COLLECTIONS_BAR_PANELS.map((panel) => (
                  <CollectionsBarPanel key={panel.id} panel={panel} filters={filters} month={month} programNames={programNames} />
                ))}
              </div>
            )}
            {tab.value !== 'PROJECTION' && (
              <div className="grid grid-cols-1 gap-6 xl:grid-cols-2">
                {FINANCIAL_PANELS.filter((panel) => panel.tab === tab.value).map((panel) =>
                  panel.chart === 'donut' ? (
                    <SnapshotDonutPanel key={panel.id} panel={panel} filters={filters} month={month} />
                  ) : (
                    <MetricPanel key={panel.id} panel={panel} filters={filters} month={month} />
                  ),
                )}
              </div>
            )}
          </TabsContent>
        ))}
      </Tabs>

      {readsDebtors && <DebtorsSection />}

      {linksSchoolYears && (
        <Link to="/financiero/anios-lectivos" className="text-sm font-semibold text-primary hover:underline">
          Configurar el cobro de los años lectivos por carrera
        </Link>
      )}
    </PageContainer>
  );
}
