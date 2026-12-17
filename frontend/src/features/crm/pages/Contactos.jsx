import { useCallback, useMemo } from 'react';
import { useNavigate } from 'react-router-dom';
import { MapPin, MessageCircle, Phone, StickyNote, MessageSquare } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { Card } from '@/components/Card';
import { EmptyState } from '@/components/EmptyState';
import { LoadErrorState } from '@/components/LoadErrorState';
import { PageContainer } from '@/components/PageContainer';
import { DataTable } from '@/components/table/DataTable';
import { TableToolbar } from '@/components/table/TableToolbar';
import { countActiveFilters } from '@/components/table/filterState';
import { formatearFecha } from '@/lib/comisiones';
import { CrmNoAccess } from '@/features/crm/components/CrmNoAccess';
import { useReviewBasePath } from '@/features/enrollment/hooks/useReviewBasePath';
import { CRM_PAGE_SIZE, useCrmContactFacets, useCrmContacts } from '@/features/crm/hooks/useProspectCrm';
import { useGridUrlState } from '@/features/crm/hooks/useGridUrlState';
import {
  CONTACT_GRID_COLUMNS,
  CONTACT_GRID_DEFAULTS,
  buildContactListParams,
  buildContactParams,
  toContactFacets,
} from '@/features/crm/lib/prospectGrid';
import { CONTACT_TYPE_LABEL, totalPagesOf } from '@/features/crm/lib/prospectCrm';

const TYPE_ICON = {
  CALL: Phone,
  MESSAGE: MessageCircle,
  VISIT: MapPin,
  NOTE: StickyNote,
};

function TypeCell({ type }) {
  const Icon = TYPE_ICON[type] ?? StickyNote;
  return (
    <span className="inline-flex items-center gap-1.5 text-size-13 text-ink">
      <Icon aria-hidden="true" className="size-4 text-ink-soft" />
      {CONTACT_TYPE_LABEL[type] ?? type}
    </span>
  );
}

function buildColumns({ onOpen }) {
  return [
    {
      id: 'prospectName',
      header: 'Interesado',
      accessorFn: (contact) => contact.prospectName,
      meta: { cardTitle: true, filterable: true, filterType: 'text', filterTitle: 'interesado', headerClassName: 'min-w-[180px]' },
      cell: ({ row }) => <span className="text-size-14 font-medium text-ink">{row.original.prospectName}</span>,
    },
    {
      id: 'type',
      header: 'Tipo',
      accessorFn: (contact) => contact.type,
      meta: { filterable: true, filterTitle: 'tipo', keepOrder: true },
      cell: ({ row }) => <TypeCell type={row.original.type} />,
    },
    {
      id: 'note',
      header: 'Qué se habló',
      accessorFn: (contact) => contact.note,
      meta: { filterable: true, filterType: 'text', filterTitle: 'nota', headerClassName: 'min-w-[240px]' },
      cell: ({ row }) => <span className="whitespace-normal text-size-13 text-ink">{row.original.note}</span>,
    },
    {
      id: 'author',
      header: 'Atendió',
      accessorFn: (contact) => contact.authorName ?? 'Sistema',
      meta: { filterable: true, filterTitle: 'quién atendió' },
      cell: ({ row }) => <span className="text-size-13 text-ink-soft">{row.original.authorName ?? 'Sistema'}</span>,
    },
    {
      id: 'createdAt',
      header: 'Fecha',
      accessorFn: (contact) => contact.createdAt,
      meta: { filterable: true, filterType: 'range', rangeKind: 'date', filterTitle: 'fecha' },
      cell: ({ row }) => <span className="text-size-13 text-ink">{formatearFecha(row.original.createdAt)}</span>,
    },
    {
      id: 'open',
      header: '',
      enableSorting: false,
      meta: { cardAction: true },
      cell: ({ row }) => (
        <Button
          type="button"
          variant="outline"
          size="sm"
          className="max-md:h-11"
          aria-label={`Abrir a ${row.original.prospectName}`}
          onClick={() => onOpen(row.original)}
        >
          Abrir
        </Button>
      ),
    },
  ];
}

export function Contactos() {
  const navigate = useNavigate();
  const basePath = useReviewBasePath();
  const { grid, update } = useGridUrlState(CONTACT_GRID_COLUMNS, CONTACT_GRID_DEFAULTS);
  const contacts = useCrmContacts(buildContactListParams(grid, CRM_PAGE_SIZE));
  const facets = useCrmContactFacets(buildContactParams(grid));

  const open = useCallback(
    (contact) => navigate(`${basePath}/crm/interesados?open=${contact.studentId}&name=${encodeURIComponent(contact.prospectName ?? '')}`),
    [navigate, basePath],
  );

  const columns = useMemo(() => buildColumns({ onOpen: open }), [open]);
  const gridFacets = useMemo(() => toContactFacets(facets.data), [facets.data]);
  const activeFilters = countActiveFilters(grid.columnFilters);
  const changeSearch = useCallback((value) => update({ search: value, page: 1 }), [update]);
  const clearFilters = useCallback(() => update({ columnFilters: [], search: '', page: 1 }), [update]);
  const isFiltered = Boolean(grid.search.trim() || activeFilters);
  const emptyNode = isFiltered ? (
    <EmptyState
      title="Ningún contacto coincide"
      description="Probá con otros filtros o borrá la búsqueda."
      action={<Button variant="outline" className="max-md:h-11" onClick={clearFilters}>Limpiar todos los filtros</Button>}
    />
  ) : (
    <EmptyState icon={MessageSquare} title="Todavía no hay contactos" description="Cuando se registre una llamada, un mensaje o una visita, aparece acá." />
  );
  const forbidden = contacts.isError && !contacts.data && contacts.error?.status === 403;

  return (
    <PageContainer title="Contactos" description="Lo último que se habló con cada interesado">
      <Card className="flex flex-col gap-3 p-3 md:p-4">
        {forbidden ? (
          <CrmNoAccess />
        ) : (
          <>
            <TableToolbar
              search={grid.search}
              onSearchChange={changeSearch}
              searchLabel="Buscar contactos"
              searchPlaceholder="Buscar por interesado o nota"
              activeFilters={activeFilters}
              onClearFilters={clearFilters}
            />
            {contacts.isError && !contacts.data ? (
              <LoadErrorState bare error={contacts.error} onRetry={contacts.refetch} resource="los contactos" />
            ) : (
              <DataTable
                manual
                compact
                className="w-full"
                caption="Contactos"
                columns={columns}
                data={contacts.data?.items}
                getRowId={(contact) => String(contact.id)}
                minWidth={860}
                isLoading={contacts.isLoading}
                isFetching={contacts.isFetching && !contacts.isLoading}
                isError={contacts.isError}
                onRetry={contacts.refetch}
                errorMessage="No pudimos cargar los contactos"
                columnFilters={grid.columnFilters}
                onColumnFiltersChange={(columnFilters) => update({ columnFilters })}
                sorting={grid.sorting}
                onSortingChange={(sorting) => update({ sorting })}
                facets={gridFacets}
                pagination={{ page: grid.page, totalPages: totalPagesOf(contacts.data), totalCount: contacts.data?.totalElements }}
                onPageChange={(page) => update({ page })}
                onRowClick={open}
                emptyState={emptyNode}
                filteredEmptyState={emptyNode}
              />
            )}
          </>
        )}
      </Card>
    </PageContainer>
  );
}
