import { useCallback, useMemo, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { Percent, Plus, TriangleAlert } from 'lucide-react';
import { EmptyState } from '@/components/EmptyState';
import { InfoTip } from '@/components/InfoTip';
import { KpiFilterChip } from '@/components/KpiFilterChip';
import { KpiSegmentedGroup } from '@/components/KpiSegmentedGroup';
import { LoadErrorState } from '@/components/LoadErrorState';
import { PageContainer } from '@/components/PageContainer';
import { ReadOnlyNotice } from '@/components/ReadOnlyNotice';
import { StatusPill } from '@/components/StatusPill';
import { DataTable } from '@/components/table/DataTable';
import { TableToolbar } from '@/components/table/TableToolbar';
import { countActiveFilters } from '@/components/table/filterState';
import { Button } from '@/components/ui/button';
import { useAuth } from '@/context/AuthContext';
import { useCursos, useProgramas } from '@/hooks/useCatalogo';
import { useMyPermissions } from '@/hooks/useMyPermissions';
import { CrmNoAccess } from '@/features/crm/components/CrmNoAccess';
import { CrmNotice } from '@/features/crm/components/CrmNotice';
import { ApproveExceptionDialog, ApproveOfferDialog, RejectOfferDialog } from '@/features/crm/components/OfferDecisionDialogs';
import { OfferSheet } from '@/features/crm/components/OfferSheet';
import { RequestOfferDialog } from '@/features/crm/components/RequestOfferDialog';
import { useDiscountOfferFacets, useDiscountOffers } from '@/features/crm/hooks/useDiscountOffers';
import { useGridUrlState } from '@/features/crm/hooks/useGridUrlState';
import {
  DEFAULT_OFFER_SEGMENT,
  OFFER_CATEGORY_LABEL,
  OFFER_DEEP_LINK,
  OFFER_GRID_COLUMNS,
  OFFER_PAGE_SIZE,
  OFFER_SEGMENTS,
  OFFER_SEGMENT_PARAM,
  OFFER_STATUS_LABEL,
  OFFER_STATUS_TONE,
  buildOfferFacetParams,
  buildOfferListParams,
  costAfter,
  effectiveOfferSorting,
  hasExpiry,
  isOpenOffer,
  offerStudentName,
  offerTargetName,
  offerTerms,
  dayOf,
  segmentCounts,
  segmentOf,
  toOfferFacets,
  untilLabel,
} from '@/features/crm/lib/offer';
import { totalPagesOf } from '@/features/crm/lib/prospectCrm';
import { formatearFecha } from '@/lib/comisiones';
import { formatMoney } from '@/lib/utils';

const READ_PERMISSION = 'crm.read_budget';
const REQUEST_PERMISSION = 'crm.request_discount_offer';
const APPROVE_PERMISSION = 'crm.approve_discount_offer';
const EXCEPTION_PERMISSION = 'crm.approve_budget_exception';
const FAILED_STATUS = 'GRANT_FAILED';

const DECISION_DIALOGS = {
  approve: ApproveOfferDialog,
  exception: ApproveExceptionDialog,
  reject: RejectOfferDialog,
};

function budgetNote(offer) {
  if (!isOpenOffer(offer)) return null;
  if (!offer.categoryBalance) return 'Saldo no disponible';
  if (offer.overBudget && offer.status === 'REQUESTED') {
    return costAfter(offer) < 0 && Number(offer.categoryBalance.amount) <= 0 ? 'Sin saldo' : `Queda ${formatMoney(offer.categoryBalance)}, fuera del tope`;
  }
  return `Queda ${formatMoney(offer.categoryBalance)}`;
}

function buildColumns({ programs, courses }) {
  return [
    {
      id: 'name',
      header: 'Interesado',
      enableSorting: false,
      accessorFn: (offer) => offerStudentName(offer),
      meta: { stickyStart: true, cardTitle: true, headerClassName: 'min-w-[180px]' },
      cell: ({ row }) => <span className="text-size-14 font-semibold text-ink">{offerStudentName(row.original)}</span>,
    },
    {
      id: 'target',
      header: 'Carrera o curso',
      enableSorting: false,
      accessorFn: (offer) => offerTargetName(offer, programs, courses),
      cell: ({ row }) => <span className="text-size-13 text-ink">{offerTargetName(row.original, programs, courses)}</span>,
    },
    {
      id: 'discount',
      header: 'Descuento',
      enableSorting: false,
      accessorFn: (offer) => offer.discountName,
      meta: { headerClassName: 'min-w-[200px]' },
      cell: ({ row }) => {
        const offer = row.original;
        const note = budgetNote(offer);
        return (
          <div className="flex flex-col gap-0.5">
            <span className="text-size-13 font-semibold text-ink">{offer.discountName}</span>
            <span className="text-size-12 text-ink-soft">{offerTerms(offer)}</span>
            <span className="text-size-12 text-ink-faint">{OFFER_CATEGORY_LABEL}{note ? ` · ${note}` : ''}</span>
          </div>
        );
      },
    },
    {
      id: 'cost',
      header: 'Costo estimado',
      accessorFn: (offer) => Number(offer.estimatedCost.amount),
      meta: { filterable: true, filterType: 'range', rangeKind: 'amount', filterTitle: 'costo estimado', align: 'right' },
      cell: ({ row }) => {
        const offer = row.original;
        return (
          <div className="flex flex-col items-end gap-0.5">
            <span className="text-size-13 font-semibold tabular-nums text-ink">{formatMoney(offer.estimatedCost)}</span>
            {offer.overBudget && offer.status === 'REQUESTED' && <span className="text-size-12 font-semibold text-warning-ink">Fuera del tope</span>}
            {offer.reservedAsException && <span className="text-size-12 font-semibold text-warning-ink">Por excepción</span>}
          </div>
        );
      },
    },
    {
      id: 'status',
      header: 'Estado',
      accessorFn: (offer) => OFFER_STATUS_LABEL[offer.status],
      meta: { filterable: true, filterTitle: 'estado', keepOrder: true },
      cell: ({ row }) => {
        const offer = row.original;
        return (
          <div className="flex flex-col gap-1">
            <StatusPill tone={OFFER_STATUS_TONE[offer.status]}>{OFFER_STATUS_LABEL[offer.status]}</StatusPill>
            {offer.status === FAILED_STATUS && <span className="text-size-12 text-ink-soft">{offer.grantFailureMessage}</span>}
          </div>
        );
      },
    },
    {
      id: 'requestedBy',
      header: 'Pedida por',
      accessorFn: (offer) => offer.requestedByName ?? '',
      meta: { filterable: true, filterTitle: 'quién la pidió' },
      cell: ({ row }) => (
        <div className="flex flex-col">
          <span className="text-size-13 text-ink">{row.original.requestedByName ?? '—'}</span>
          <span className="text-size-12 text-ink-soft">{formatearFecha(dayOf(row.original.requestedAt))}</span>
        </div>
      ),
    },
    {
      id: 'expiresAt',
      header: 'Vence',
      accessorFn: (offer) => offer.expiresAt,
      cell: ({ row }) => {
        const offer = row.original;
        if (!hasExpiry(offer)) return <span className="text-size-13 text-ink-faint">—</span>;
        return (
          <div className="flex flex-col">
            <span className="text-size-13 text-ink">{formatearFecha(dayOf(offer.expiresAt))}</span>
            <span className="text-size-12 text-ink-soft">{offer.status === 'EXPIRED' ? 'Venció' : untilLabel(offer.expiresAt)}</span>
          </div>
        );
      },
    },
  ];
}

function nameMap(list) {
  return new Map((list ?? []).map((item) => [item.id, item.name]));
}

export function Ofertas() {
  const { usuario } = useAuth();
  const { permissionCodes } = useMyPermissions();
  const canRead = permissionCodes?.has(READ_PERMISSION) ?? true;
  const canRequest = permissionCodes?.has(REQUEST_PERMISSION) ?? false;
  const canApprove = permissionCodes?.has(APPROVE_PERMISSION) ?? false;
  const canApproveException = permissionCodes?.has(EXCEPTION_PERMISSION) ?? false;
  const [searchParams, setSearchParams] = useSearchParams();
  const { grid, update } = useGridUrlState(OFFER_GRID_COLUMNS);
  const segment = segmentOf(searchParams.get(OFFER_SEGMENT_PARAM) ?? DEFAULT_OFFER_SEGMENT);
  const openOfferId = searchParams.get(OFFER_DEEP_LINK);
  const [requesting, setRequesting] = useState(false);
  const [decision, setDecision] = useState(null);
  const programs = useProgramas();
  const courses = useCursos();
  const offers = useDiscountOffers(buildOfferListParams(grid, segment, OFFER_PAGE_SIZE));
  const facets = useDiscountOfferFacets(buildOfferFacetParams(grid));
  const programNames = useMemo(() => nameMap(programs.data), [programs.data]);
  const courseNames = useMemo(() => nameMap(courses.data), [courses.data]);
  const columns = useMemo(() => buildColumns({ programs: programNames, courses: courseNames }), [programNames, courseNames]);
  const gridFacets = useMemo(() => toOfferFacets(facets.data), [facets.data]);
  const counts = useMemo(() => segmentCounts(facets.data), [facets.data]);
  const failedCount = facets.data?.status.find((entry) => entry.value === FAILED_STATUS)?.count ?? 0;
  const activeFilters = countActiveFilters(grid.columnFilters);
  const isFiltered = Boolean(grid.search.trim() || activeFilters || segment.key !== 'all');
  const access = useMemo(
    () => ({ canApprove, canApproveException, currentPersonId: usuario?.id ?? null }),
    [canApprove, canApproveException, usuario?.id],
  );

  const writeParam = useCallback(
    (key, value) =>
      setSearchParams(
        (previous) => {
          const next = new URLSearchParams(previous);
          if (value) next.set(key, value);
          else next.delete(key);
          if (key === OFFER_SEGMENT_PARAM) next.delete('page');
          return next;
        },
        { replace: true },
      ),
    [setSearchParams],
  );
  const changeSegment = useCallback((key) => writeParam(OFFER_SEGMENT_PARAM, key), [writeParam]);
  const openOffer = useCallback((offer) => writeParam(OFFER_DEEP_LINK, String(offer.id)), [writeParam]);
  const closeOffer = useCallback(() => writeParam(OFFER_DEEP_LINK, null), [writeParam]);
  const changeSearch = useCallback((value) => update({ search: value, page: 1 }), [update]);
  const clearFilters = useCallback(() => {
    update({ columnFilters: [], search: '', page: 1 });
    writeParam(OFFER_SEGMENT_PARAM, 'all');
  }, [update, writeParam]);
  const showFailed = useCallback(() => {
    changeSegment('approved');
    update({ columnFilters: [{ id: 'status', value: [FAILED_STATUS] }], page: 1 });
  }, [changeSegment, update]);

  const forbidden = !canRead || (offers.isError && !offers.data && offers.error?.status === 403);
  const failed = offers.isError && !offers.data && !forbidden;
  const DecisionDialog = decision ? DECISION_DIALOGS[decision.kind] : null;
  const requestButton = canRequest && (
    <Button type="button" className="h-11 max-md:w-full md:h-10" onClick={() => setRequesting(true)}>
      <Plus aria-hidden="true" />
      Pedir oferta
    </Button>
  );
  const emptyNode = isFiltered ? (
    <EmptyState variant="filtered" title="Ninguna oferta coincide" description="Probá con otros filtros o borrá la búsqueda." onClearFilters={clearFilters} />
  ) : (
    <EmptyState
      icon={Percent}
      title="Todavía no hay ofertas"
      description="Cuando alguien pida una oferta de descuento para un interesado, va a aparecer acá."
      action={requestButton || undefined}
    />
  );

  return (
    <PageContainer
      title="Ofertas"
      titleHelp={
        <InfoTip label="Cómo funcionan las ofertas">
          Becas y descuentos individuales, pedidos caso por caso. Las promociones masivas van por Campañas. Dirección aprueba cada oferta y, al hacerlo, se reserva su costo del presupuesto.
        </InfoTip>
      }
      action={!forbidden && requestButton}
    >
      {forbidden ? (
        <CrmNoAccess />
      ) : (
        <div className="flex flex-col gap-3">
          {!canRequest && !canApprove && (
            <ReadOnlyNotice>Tu rol puede ver las ofertas, pero no pedirlas ni aprobarlas.</ReadOnlyNotice>
          )}
          {failedCount > 0 && !activeFilters && (
            <CrmNotice icon={TriangleAlert} tone="warning">
              <span>
                <b>{failedCount} {failedCount === 1 ? 'oferta no pudo otorgarse' : 'ofertas no pudieron otorgarse'}.</b> La reserva sigue en el presupuesto y se resuelve en Facturación.
              </span>
              <Button type="button" variant="outline" size="sm" className="w-fit" onClick={showFailed}>Ver otorgamientos fallidos</Button>
            </CrmNotice>
          )}
          <KpiSegmentedGroup label="Estado de la oferta">
            {OFFER_SEGMENTS.map((item) => (
              <KpiFilterChip
                key={item.key}
                variant="segmented"
                label={item.label}
                count={counts[item.key]}
                pressed={segment.key === item.key}
                onClick={() => changeSegment(item.key)}
              />
            ))}
          </KpiSegmentedGroup>
          <TableToolbar
            search={grid.search}
            onSearchChange={changeSearch}
            searchLabel="Buscar ofertas"
            searchPlaceholder="Buscar por interesado o carrera"
            activeFilters={activeFilters}
            onClearFilters={clearFilters}
          />
          {failed ? (
            <LoadErrorState bare error={offers.error} onRetry={offers.refetch} resource="las ofertas" />
          ) : (
            <DataTable
              manual
              compact
              className="w-full"
              caption="Ofertas de descuento"
              columns={columns}
              data={offers.data?.items}
              getRowId={(offer) => String(offer.id)}
              minWidth={1100}
              isLoading={offers.isLoading}
              isFetching={offers.isFetching && !offers.isLoading}
              isError={offers.isError}
              onRetry={offers.refetch}
              errorMessage="No pudimos cargar las ofertas"
              columnFilters={grid.columnFilters}
              onColumnFiltersChange={(columnFilters) => update({ columnFilters, page: 1 })}
              sorting={effectiveOfferSorting(grid.sorting)}
              onSortingChange={(sorting) => update({ sorting })}
              facets={gridFacets}
              pagination={{ page: grid.page, totalPages: totalPagesOf(offers.data), totalCount: offers.data?.totalElements }}
              onPageChange={(page) => update({ page })}
              onRowClick={openOffer}
              emptyState={emptyNode}
              filteredEmptyState={emptyNode}
            />
          )}
        </div>
      )}
      <OfferSheet
        offerId={openOfferId}
        programs={programNames}
        courses={courseNames}
        access={access}
        onClose={closeOffer}
        onDecide={(kind, offer) => setDecision({ kind, offer })}
      />
      {requesting && <RequestOfferDialog open onOpenChange={(open) => !open && setRequesting(false)} />}
      {DecisionDialog && <DecisionDialog key={`${decision.kind}-${decision.offer.id}`} offer={decision.offer} onClose={() => setDecision(null)} />}
    </PageContainer>
  );
}
