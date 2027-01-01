import { useState } from 'react';
import { FolderOpen } from 'lucide-react';
import { DataTable } from '@/components/table/DataTable';
import { PageContainer } from '@/components/PageContainer';
import { Card } from '@/components/Card';
import { EmptyState } from '@/components/EmptyState';
import { InfoTip } from '@/components/InfoTip';
import { TableToolbar } from '@/components/table/TableToolbar';
import { StatusPill } from '@/components/StatusPill';
import { Button } from '@/components/ui/button';
import { useDebouncedValue } from '@/hooks/useDebouncedValue';
import { useRoleCatalog } from '@/hooks/useRoleCatalog';
import { AUDIT_ACTION_CODES, auditActionLabel, auditActionTone, auditEntityLabel, auditReasonLabel, auditRoleCodes, auditRoleLabel } from '@/features/audit/lib/auditLabels';
import { formatDate } from '@/lib/billing';
import { auditActorName } from '@/features/audit/lib/auditPayload';
import { AuditDetailSheet } from '@/features/audit/components/AuditDetailSheet';
import { AuditFiltersPopover } from '@/features/audit/components/AuditFiltersPopover';
import { activeAuditFilterCount, actorSearchFor, actorSearchInput, applyAuditColumnFilters, auditColumnFilters, EMPTY_AUDIT_FILTERS, generalSearchFor, hasAuditFilters, isAuditRangeInvalid } from '@/features/audit/lib/auditFilters';
import { useAuditLog } from '@/features/audit/hooks/useAuditLog';

const ACTOR_SEARCH_DEBOUNCE_MS = 300;

const PAGE_HELP = (
  <InfoTip label="Sobre la auditoría">
    Cada cambio sensible queda registrado con quién lo hizo, cuándo y por qué. Tocá un evento para ver qué cambió.
  </InfoTip>
);

const timeOf = (value) => (value?.includes('T') ? `${value.split('T')[1].slice(0, 5)} h` : '');

const ACTION_FACET_OPTIONS = {
  action: AUDIT_ACTION_CODES.map((value) => ({ value, label: auditActionLabel(value) })),
};

function ActorRoleLabel({ code }) {
  const { labelOf } = useRoleCatalog();
  return auditRoleLabel(code, labelOf);
}

const SERVER_SORT_FIELDS = { occurredAt: 'occurredAt', actorRole: 'actorRole', action: 'action', entity: 'entityType', reason: 'reason' };

const BASE_COLUMNS = [
  {
    id: 'occurredAt',
    header: 'Fecha',
    accessorFn: (event) => event.occurredAt,
    cell: ({ row }) => (
      <span className="whitespace-nowrap tabular-nums">
        {formatDate(row.original.occurredAt)}
        <span className="block text-size-12 text-ink-faint">{timeOf(row.original.occurredAt)}</span>
      </span>
    ),
  },
  {
    id: 'actor',
    header: 'Actor',
    accessorFn: auditActorName,
    meta: { filterable: true, filterType: 'text', filterTitle: 'actor' },
    cell: ({ row }) => (
      <span>
        {auditActorName(row.original)}
        <span className="text-size-12 text-ink-faint md:hidden"> · <ActorRoleLabel code={row.original.actorRole} /></span>
        {row.original.actorPersonId && <span className="block text-size-12 text-ink-faint tabular-nums">#{row.original.actorPersonId}</span>}
      </span>
    ),
    enableSorting: false,
  },
  {
    id: 'actorRole',
    header: 'Rol',
    accessorFn: (event) => event.actorRole,
    meta: { filterable: true, filterTitle: 'rol', hideInCard: true },
    cell: ({ row }) => <StatusPill tone="neutral"><ActorRoleLabel code={row.original.actorRole} /></StatusPill>,
  },
  {
    id: 'action',
    header: 'Acción',
    accessorFn: (event) => event.action,
    meta: { cardTitle: true, filterable: true, filterTitle: 'acción' },
    cell: ({ row }) => <StatusPill tone={auditActionTone(row.original.action)}>{auditActionLabel(row.original.action)}</StatusPill>,
  },
  {
    id: 'entity',
    header: 'Entidad',
    accessorFn: (event) => event.entityType,
    cell: ({ row }) => (
      <span>
        {auditEntityLabel(row.original.entityType)}
        <span className="block text-size-12 text-ink-faint tabular-nums">#{row.original.entityId}</span>
      </span>
    ),
  },
  {
    id: 'reason',
    header: 'Motivo',
    accessorFn: (event) => event.reason,
    meta: { cardBlock: true },
    cell: ({ row }) => <span className="block max-w-72 text-ink-soft">{auditReasonLabel(row.original.reason) || '—'}</span>,
  },
];

const withReasonFilter = (column) =>
  column.id === 'reason' ? { ...column, meta: { ...column.meta, filterable: true, filterType: 'text', filterTitle: 'motivo' } } : column;

const SORTABLE_COLUMNS = BASE_COLUMNS.map(withReasonFilter);
const UNSORTABLE_COLUMNS = BASE_COLUMNS.map((column) => ({ ...column, enableSorting: false }));

function sortParamOf(sorting) {
  const [first] = sorting;
  const field = first && SERVER_SORT_FIELDS[first.id];
  return field ? `${field},${first.desc ? 'desc' : 'asc'}` : '';
}

export function AuditLogPage({ endpoint, deniedAudience }) {
  const { roles, labelOf } = useRoleCatalog();
  const facetOptions = {
    actorRole: auditRoleCodes(roles).map((value) => ({ value, label: auditRoleLabel(value, labelOf) })),
    ...ACTION_FACET_OPTIONS,
  };
  const [filters, setFilters] = useState(EMPTY_AUDIT_FILTERS);
  const [page, setPage] = useState(1);
  const [selected, setSelected] = useState(null);
  const [sorting, setSorting] = useState([]);
  const serverSorts = endpoint === '/audit-log';
  const rangeInvalid = isAuditRangeInvalid(filters);
  const debouncedActor = useDebouncedValue(filters.actor, ACTOR_SEARCH_DEBOUNCE_MS);
  const debouncedSearch = useDebouncedValue(filters.search, ACTOR_SEARCH_DEBOUNCE_MS);
  const debouncedReason = useDebouncedValue(filters.reason, ACTOR_SEARCH_DEBOUNCE_MS);
  const actorSearch = actorSearchFor(actorSearchInput(filters.actor, debouncedActor));
  const generalSearch = serverSorts ? generalSearchFor(actorSearchInput(filters.search, debouncedSearch)) : '';
  const reasonSearch = serverSorts ? actorSearchInput(filters.reason, debouncedReason).trim() : '';
  const queryFilters = {
    q: generalSearch,
    reason: reasonSearch,
    actions: filters.actions,
    roles: filters.roles,
    entityTypes: filters.entityTypes,
    entityId: filters.entityId,
    from: rangeInvalid ? '' : filters.from,
    to: rangeInvalid ? '' : filters.to,
    sort: serverSorts ? sortParamOf(sorting) : '',
    ...actorSearch,
  };
  const query = useAuditLog(endpoint, queryFilters, page);

  const changeFilters = (next) => {
    setFilters(next);
    setPage(1);
  };
  const clearFilters = () => changeFilters(EMPTY_AUDIT_FILTERS);

  if (query.isError && query.error?.status === 403) {
    return (
      <PageContainer title="Auditoría">
        <Card className="flex flex-1 flex-col p-12" role="alert">
          <EmptyState variant="forbidden" title="No tenés acceso a esta pantalla" description={`La auditoría está disponible solo para ${deniedAudience}.`} />
        </Card>
      </PageContainer>
    );
  }

  const totalPages = query.data ? Math.max(1, Math.ceil(query.data.totalElements / query.data.size)) : 1;
  const filtered = hasAuditFilters(filters);
  const activeCount = activeAuditFilterCount(filters);
  const clearAction = (
    <Button className="min-h-11 md:min-h-8" type="button" variant="outline" onClick={clearFilters}>Limpiar filtros</Button>
  );
  const emptyState = (
    <EmptyState
      icon={FolderOpen}
      title="Todavía no hay actividad registrada"
      description="Las bajas, cambios de comisión, reseteos de clave e importaciones van a aparecer acá."
    />
  );
  const filteredEmptyState = (
    <EmptyState
      variant="filtered"
      title="Ningún evento coincide"
      description="Probá con otros filtros o quitá alguno para ver más resultados."
      action={clearAction}
    />
  );

  return (
    <PageContainer title="Auditoría" titleHelp={PAGE_HELP} description="Quién hizo qué y cuándo. El registro no se puede editar.">
      <TableToolbar
        search={serverSorts ? filters.search : filters.actor}
        onSearchChange={(text) => changeFilters(serverSorts ? { ...filters, search: text } : { ...filters, actor: text })}
        searchLabel="Buscar en la auditoría"
        searchPlaceholder={serverSorts ? 'Buscar por actor, acción o motivo' : 'Buscar por actor'}
        activeFilters={activeCount}
        onClearFilters={clearFilters}
      >
        <AuditFiltersPopover filters={filters} onChange={changeFilters} />
      </TableToolbar>
      {rangeInvalid && (
        <p role="alert" className="text-size-14 font-semibold text-danger">La fecha «Desde» no puede ser posterior a «Hasta».</p>
      )}
      <DataTable
        manual
        caption="Auditoría"
        columns={serverSorts ? SORTABLE_COLUMNS : UNSORTABLE_COLUMNS}
        sorting={sorting}
        onSortingChange={(next) => {
          setSorting(next);
          setPage(1);
        }}
        data={query.data?.items}
        getRowId={(event) => String(event.id)}
        onRowClick={setSelected}
        minWidth={880}
        isLoading={query.isLoading}
        isFetching={query.isFetching && !query.isLoading}
        isError={query.isError}
        onRetry={query.refetch}
        errorMessage="No pudimos cargar la auditoría"
        columnFilters={auditColumnFilters(filters)}
        onColumnFiltersChange={(columnFilters) => changeFilters(applyAuditColumnFilters(filters, columnFilters))}
        facets={facetOptions}
        pagination={{ page, totalPages, totalCount: query.data?.totalElements ?? 0 }}
        onPageChange={setPage}
        emptyState={filtered ? filteredEmptyState : emptyState}
        filteredEmptyState={filteredEmptyState}
      />
      <AuditDetailSheet event={selected} onClose={() => setSelected(null)} />
    </PageContainer>
  );
}
