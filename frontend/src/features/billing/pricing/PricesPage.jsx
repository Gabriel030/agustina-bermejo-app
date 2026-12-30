import { useMemo, useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { CalendarClock, FileClock, TriangleAlert } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs';
import { ExamRightTab } from '../exam-right/ExamRightTab';
import { useActiveRole } from '@/hooks/useActiveRole';
import { EmptyState } from '@/components/EmptyState';
import { LoadErrorState } from '@/components/LoadErrorState';
import { PageContainer } from '@/components/PageContainer';
import { StatCard } from '@/components/StatCard';
import { StatusPill } from '@/components/StatusPill';
import { DataTable } from '@/components/table/DataTable';
import { TableToolbar } from '@/components/table/TableToolbar';
import { FEE_TYPE_LABELS, formatDate } from '@/lib/billing';
import { formatMoney } from '@/lib/utils';
import { inboxPath } from '../authorization/authorizationRequests';
import { useOfferNames } from '../hooks/useOfferNames';
import { PRICE_STATUS, amountOf, countByPresence, offerKind, offerName, priceStatusKey, priceStatusKeys } from './pricing';
import { usePrices } from './usePrices';
import { useCan } from '@/hooks/useCan';

const FILTERS = [
  { key: 'PROPOSAL', label: 'Propuestas pendientes', icon: FileClock },
  { key: 'SCHEDULED', label: 'Aumentos programados', icon: CalendarClock },
  { key: 'NONE', label: 'Conceptos sin precio', icon: TriangleAlert },
];

function hintFor(key, count, decides) {
  if (key === 'PROPOSAL') return decides ? 'Para aprobar' : 'Esperan la decisión de Dirección';
  if (key === 'SCHEDULED') return 'Todavía no vigentes';
  return count === 0 ? 'Todos tienen precio vigente' : 'No se pueden facturar';
}

const KIND_TONE = { Carrera: 'accent', Curso: 'neutral' };

function conceptOf(price) {
  return FEE_TYPE_LABELS[price.feeType] ?? price.description;
}

function nextChangeOf(price) {
  const next = price.nextScheduledVersion;
  return next ? `${formatDate(next.effectiveFrom)} · ${formatMoney(next.finalAmount)}` : null;
}

function rowActionOf(price, roleBase, appliesDirectly) {
  const listPath = `/${roleBase}/precios`;
  if (price.openProposal) return { label: 'Revisar propuesta', to: inboxPath(roleBase) };
  if (!price.currentVersion) return { label: 'Cargar precio', to: `${listPath}/${price.priceId}/nueva-version` };
  return { label: appliesDirectly ? 'Programar cambio' : 'Proponer cambio', to: `${listPath}/${price.priceId}/nueva-version` };
}

function buildColumns(roleBase, appliesDirectly) {
  return [
    {
      id: 'concept',
      header: 'Concepto',
      accessorFn: (row) => row.concept,
      meta: { cardTitle: true, headerClassName: 'min-w-[200px]', filterable: true, filterType: 'text', filterTitle: 'concepto' },
      cell: ({ row }) => (
        <div className="flex min-w-0 flex-col whitespace-normal">
          <span className="font-heading text-size-14 font-semibold leading-tight text-ink">{row.original.concept}</span>
          <span className="text-size-12 text-ink-faint">{row.original.offer}</span>
        </div>
      ),
    },
    {
      id: 'offer',
      header: 'Oferta',
      accessorFn: (row) => row.offer,
      meta: { filterable: true, filterType: 'text', filterTitle: 'oferta' },
      cell: ({ row }) => <span className="whitespace-normal text-size-13 text-ink">{row.original.offer}</span>,
    },
    {
      id: 'kind',
      header: 'Tipo',
      accessorFn: (row) => row.kind,
      meta: { filterable: true, filterTitle: 'tipo' },
      cell: ({ row }) => <StatusPill tone={KIND_TONE[row.original.kind]}>{row.original.kind}</StatusPill>,
    },
    {
      id: 'amount',
      header: 'Importe',
      accessorFn: (row) => row.amount,
      meta: { align: 'right', filterable: true, filterType: 'range', rangeKind: 'amount', filterTitle: 'importe' },
      cell: ({ row }) => (
        <span className="font-semibold tabular-nums text-ink">
          {row.original.price.currentVersion ? formatMoney(row.original.price.currentVersion.finalAmount) : '—'}
        </span>
      ),
    },
    {
      id: 'since',
      header: 'Vigente desde',
      accessorFn: (row) => row.since,
      meta: { filterable: true, filterType: 'range', rangeKind: 'date', filterTitle: 'vigencia' },
      cell: ({ row }) => <span className="text-size-13 text-ink-soft">{row.original.since ? formatDate(row.original.since) : '—'}</span>,
    },
    {
      id: 'nextChange',
      header: 'Próximo cambio',
      accessorFn: (row) => row.nextChangeFrom,
      meta: { filterable: true, filterType: 'range', rangeKind: 'date', filterTitle: 'próximo cambio' },
      cell: ({ row }) => {
        const next = row.original.nextChange;
        const year = row.original.price.nextScheduledVersion?.appliesToLectiveYear;
        if (!next) return <span className="text-ink-faint">—</span>;
        return (
          <div className="flex flex-col whitespace-normal">
            <span className="text-size-13 tabular-nums text-ink">{next}</span>
            {year != null && <span className="text-size-12 text-ink-faint">Matrícula anticipada {year}</span>}
          </div>
        );
      },
    },
    {
      id: 'status',
      header: 'Estado',
      accessorFn: (row) => row.statusLabel,
      meta: { filterable: true, filterTitle: 'estado' },
      cell: ({ row }) => <StatusPill tone={row.original.statusTone}>{row.original.statusLabel}</StatusPill>,
    },
    {
      id: 'action',
      header: '',
      enableSorting: false,
      meta: { cardAction: true },
      cell: ({ row }) => {
        const action = rowActionOf(row.original.price, roleBase, appliesDirectly);
        return (
          <Button asChild variant="outline" size="sm" className="pointer-coarse:min-h-11">
            <Link to={action.to}>{action.label}</Link>
          </Button>
        );
      },
    },
  ];
}

function toRow(price, names) {
  const status = PRICE_STATUS[priceStatusKey(price)];
  return {
    id: price.priceId,
    price,
    concept: conceptOf(price),
    offer: offerName(price, names),
    kind: offerKind(price),
    amount: price.currentVersion ? amountOf(price.currentVersion.finalAmount) : null,
    since: price.currentVersion?.effectiveFrom ?? null,
    nextChange: nextChangeOf(price),
    nextChangeFrom: price.nextScheduledVersion?.effectiveFrom ?? null,
    statusLabel: status.label,
    statusTone: status.tone,
  };
}

export function PricesPage() {
  const { roleBase } = useActiveRole();
  const navigate = useNavigate();
  const prices = usePrices();
  const names = useOfferNames();
  const [filter, setFilter] = useState(null);
  const [search, setSearch] = useState('');
  const [params, setParams] = useSearchParams();
  const tab = params.get('tab') === 'derecho-de-examen' ? 'derecho-de-examen' : 'precios';
  const showTab = (value) => setParams(value === 'precios' ? {} : { tab: value }, { replace: true });

  const list = useMemo(() => prices.data ?? [], [prices.data]);
  const counts = useMemo(() => countByPresence(list), [list]);
  const appliesDirectly = useCan('billing.apply_pricing_and_configuration_without_approval');
  const decides = useCan('billing.decide_authorization_request');
  const columns = useMemo(() => buildColumns(roleBase, appliesDirectly), [roleBase, appliesDirectly]);

  const rows = useMemo(() => {
    const term = search.trim().toLowerCase();
    return list
      .filter((price) => !filter || priceStatusKeys(price).includes(filter))
      .map((price) => toRow(price, names))
      .filter((row) => !term || row.offer.toLowerCase().includes(term) || row.concept.toLowerCase().includes(term));
  }, [list, filter, search, names]);

  const missingExamFees = list.filter((price) => price.feeType === 'EXAM_FEE' && offerKind(price) === 'Carrera' && !price.currentVersion).length;
  const hasNarrowing = Boolean(filter) || search.trim() !== '';

  return (
    <PageContainer title="Precios" description="El precio de cada concepto de cada carrera y curso, con sus cambios programados.">
      <Tabs value={tab} onValueChange={showTab}>
        <TabsList variant="line">
          <TabsTrigger value="precios">Precios</TabsTrigger>
          <TabsTrigger value="derecho-de-examen">Derecho de examen</TabsTrigger>
        </TabsList>
        <TabsContent value="derecho-de-examen" className="pt-4">
          <ExamRightTab pricesMissing={missingExamFees} onShowPrices={() => showTab('precios')} />
        </TabsContent>
        <TabsContent value="precios" className="flex flex-col gap-4 pt-4">
      {prices.isError ? (
        <LoadErrorState error={prices.error} onRetry={prices.refetch} resource="los precios" bare />
      ) : (
        <>
          <div className="grid grid-cols-1 items-stretch gap-4 sm:grid-cols-3">
            {FILTERS.map((item) => (
              <Button
                key={item.key}
                type="button"
                variant="ghost"
                size="inline"
                aria-pressed={filter === item.key}
                onClick={() => setFilter(filter === item.key ? null : item.key)}
                className="h-auto min-h-11 w-full min-w-0 items-stretch justify-start rounded-card p-0 text-left font-normal hover:bg-transparent focus-visible:ring-0 focus-visible:outline-2 focus-visible:outline-solid focus-visible:outline-offset-2 focus-visible:outline-(--focus-ring)"
              >
                <StatCard
                  label={item.label}
                  icon={item.icon}
                  hint={prices.isLoading ? undefined : hintFor(item.key, counts[item.key], decides)}
                  className={`w-full ${filter === item.key ? 'ring-2 ring-primary/50' : ''}`}
                >
                  <span className="font-heading text-3xl font-bold text-ink">{prices.isLoading ? '—' : counts[item.key]}</span>
                </StatCard>
              </Button>
            ))}
          </div>
          <div className="flex flex-col gap-3">
            <TableToolbar
              search={search}
              onSearchChange={setSearch}
              searchLabel="Buscar precios"
              searchPlaceholder="Buscar por carrera, curso o concepto"
            >
              {filter && (
                <Button variant="link" size="inline" type="button" onClick={() => setFilter(null)} className="text-sm font-semibold">
                  Quitar filtro: {FILTERS.find((item) => item.key === filter).label}
                </Button>
              )}
            </TableToolbar>
            <DataTable
              columns={columns}
              data={rows}
              getRowId={(row) => String(row.id)}
              isLoading={prices.isLoading}
              caption="Precios por concepto"
              minWidth={960}
              initialSorting={[{ id: 'offer', desc: false }]}
              onRowClick={(row) => navigate(`/${roleBase}/precios/${row.price.priceId}`)}
              emptyState={
                <EmptyState
                  variant={hasNarrowing ? 'filtered' : 'initial'}
                  title={hasNarrowing ? 'Ningún precio coincide con el filtro' : 'Todavía no hay precios'}
                  description={hasNarrowing ? undefined : 'Los precios nacen junto con cada carrera o curso.'}
                />
              }
            />
          </div>
        </>
      )}
        </TabsContent>
      </Tabs>
    </PageContainer>
  );
}
