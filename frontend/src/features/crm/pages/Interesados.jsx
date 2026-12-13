import { useCallback, useMemo, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { Button } from '@/components/ui/button';
import { CrmNoAccess } from '@/features/crm/components/CrmNoAccess';
import { useReviewBasePath } from '@/features/enrollment/hooks/useReviewBasePath';
import { Card } from '@/components/Card';
import { EmptyState } from '@/components/EmptyState';
import { LoadErrorState } from '@/components/LoadErrorState';
import { PageContainer } from '@/components/PageContainer';
import { StatusPill } from '@/components/StatusPill';
import { DataTable } from '@/components/table/DataTable';
import { TableToolbar } from '@/components/table/TableToolbar';
import { countActiveFilters } from '@/components/table/filterState';
import { useAuth } from '@/context/AuthContext';
import { useMyPermissions } from '@/hooks/useMyPermissions';
import { formatearFecha } from '@/lib/comisiones';
import { ProspectPanel } from '@/features/crm/components/ProspectPanel';
import { useAssignableStaff, useCrmProspectFacets, useCrmProspects, CRM_PAGE_SIZE } from '@/features/crm/hooks/useProspectCrm';
import { useGridUrlState } from '@/features/crm/hooks/useGridUrlState';
import {
  PROSPECT_GRID_COLUMNS,
  buildProspectListParams,
  buildProspectParams,
  toProspectFacets,
} from '@/features/crm/lib/prospectGrid';
import { SOURCE_LABEL, STAGE_LABEL, STAGE_TONE, fullName, totalPagesOf } from '@/features/crm/lib/prospectCrm';

const MANAGE_PERMISSION = 'enrollment.manage_prospects';

function buildColumns() {
  return [
    {
      id: 'name',
      header: 'Interesado',
      accessorFn: fullName,
      meta: { stickyStart: true, cardTitle: true, headerClassName: 'min-w-[200px]', filterable: true, filterType: 'text', filterTitle: 'interesado' },
      cell: ({ row }) => (
        <div className="flex min-w-0 flex-col whitespace-normal">
          <span className="font-heading text-size-14 font-semibold leading-tight text-ink">{fullName(row.original)}</span>
          <span className="text-size-12 text-ink-faint">{row.original.email}</span>
        </div>
      ),
    },
    {
      id: 'stage',
      header: 'Etapa',
      accessorFn: (prospect) => STAGE_LABEL[prospect.stage],
      meta: { filterable: true, filterTitle: 'etapa' },
      cell: ({ row }) => <StatusPill tone={STAGE_TONE[row.original.stage] ?? 'neutral'}>{STAGE_LABEL[row.original.stage] ?? row.original.stage}</StatusPill>,
    },
    {
      id: 'source',
      header: 'Origen',
      accessorFn: (prospect) => SOURCE_LABEL[prospect.source] ?? '—',
      meta: { filterable: true, filterTitle: 'origen' },
      cell: ({ row }) => <span className="text-size-13 text-ink">{SOURCE_LABEL[row.original.source] ?? '—'}</span>,
    },
    {
      id: 'assignee',
      header: 'Responsable',
      accessorFn: (prospect) => prospect.assignedPersonName ?? 'Sin asignar',
      meta: { filterable: true, filterTitle: 'responsable' },
      cell: ({ row }) =>
        row.original.assignedPersonName ? (
          <span className="text-size-13 text-ink">{row.original.assignedPersonName}</span>
        ) : (
          <span className="text-size-13 text-ink-faint">Sin asignar</span>
        ),
    },
    {
      id: 'lastContactAt',
      header: 'Último contacto',
      accessorFn: (prospect) => prospect.lastContactAt,
      meta: { filterable: true, filterTitle: 'último contacto' },
      cell: ({ row }) =>
        row.original.lastContactAt ? (
          <span className="text-size-13 text-ink">{formatearFecha(row.original.lastContactAt)}</span>
        ) : (
          <span className="text-size-13 text-ink-faint">Sin contacto</span>
        ),
    },
    {
      id: 'nextTaskDueDate',
      header: 'Próxima tarea',
      accessorFn: (prospect) => prospect.nextTaskDueDate,
      meta: { hideInCard: false },
      cell: ({ row }) =>
        row.original.nextTaskDueDate ? (
          <span className="text-size-13 text-ink">{formatearFecha(row.original.nextTaskDueDate)}</span>
        ) : (
          <span className="text-size-13 text-ink-faint">—</span>
        ),
    },
    {
      id: 'registeredAt',
      header: 'Registrado',
      accessorFn: (prospect) => prospect.registeredAt,
      meta: { filterable: true, filterType: 'range', rangeKind: 'date', filterTitle: 'fecha de registro' },
      cell: ({ row }) => <span className="text-size-13 text-ink">{formatearFecha(row.original.registeredAt)}</span>,
    },
    {
      id: 'documents',
      header: 'Documentación',
      accessorFn: (prospect) => prospect.missingDocuments.length,
      enableSorting: false,
      cell: ({ row }) =>
        row.original.missingDocuments.length === 0 ? (
          <span className="text-size-13 text-success">Completa</span>
        ) : (
          <span className="text-size-13 text-warning-ink">Faltan {row.original.missingDocuments.length}</span>
        ),
    },
  ];
}

export function Interesados() {
  const { usuario } = useAuth();
  const { permissionCodes } = useMyPermissions();
  const canManage = permissionCodes?.has(MANAGE_PERMISSION) ?? false;
  const currentPersonId = usuario?.id ?? null;
  const [searchParams] = useSearchParams();
  const [selectedId, setSelectedId] = useState(() => Number(searchParams.get('open')) || null);
  const basePath = useReviewBasePath();
  const { grid, update } = useGridUrlState(PROSPECT_GRID_COLUMNS);

  const prospects = useCrmProspects(buildProspectListParams(grid, CRM_PAGE_SIZE));
  const facets = useCrmProspectFacets(buildProspectParams(grid));
  const staff = useAssignableStaff();
  const items = prospects.data?.items;
  const selected = useMemo(() => {
    if (!selectedId) return null;
    const found = items?.find((item) => item.id === selectedId);
    if (found) return { ...found, displayName: fullName(found) };
    return { id: selectedId, displayName: searchParams.get('name') ?? 'Interesado' };
  }, [items, selectedId, searchParams]);
  const assignees = useMemo(() => {
    if (staff.data) return staff.data;
    return usuario ? [{ id: usuario.id, nombre: usuario.nombre, apellido: usuario.apellido }] : [];
  }, [staff.data, usuario]);
  const columns = useMemo(() => buildColumns(), []);
  const gridFacets = useMemo(() => toProspectFacets(facets.data), [facets.data]);
  const activeFilters = countActiveFilters(grid.columnFilters);
  const isFiltered = Boolean(grid.search.trim() || activeFilters);

  const changeSearch = useCallback((value) => update({ search: value, page: 1 }), [update]);
  const clearFilters = useCallback(() => update({ columnFilters: [], search: '', page: 1 }), [update]);

  if (prospects.isError && !prospects.data) {
    return (
      <PageContainer title="Interesados">
        {prospects.error?.status === 403 ? <CrmNoAccess /> : <LoadErrorState error={prospects.error} onRetry={prospects.refetch} resource="los interesados" />}
      </PageContainer>
    );
  }

  return (
    <PageContainer
      title="Interesados"
      description="Personas que preguntaron por una carrera o curso y todavía no se inscribieron."
      action={
        canManage ? (
          <Button asChild className="max-md:h-11">
            <Link to={`${basePath}/alumnos/nuevo`}>Nuevo interesado</Link>
          </Button>
        ) : null
      }
    >
      <Card className="flex flex-col gap-3 p-3 md:p-4">
        <TableToolbar
          search={grid.search}
          onSearchChange={changeSearch}
          searchLabel="Buscar interesados"
          searchPlaceholder="Buscar por nombre o email"
          activeFilters={activeFilters}
          onClearFilters={clearFilters}
        />
        <DataTable
          manual
          compact
          className="w-full"
          columns={columns}
          data={prospects.data?.items}
          getRowId={(prospect) => String(prospect.id)}
          minWidth={980}
          isLoading={prospects.isLoading}
          isFetching={prospects.isFetching && !prospects.isLoading}
          isError={prospects.isError}
          onRetry={prospects.refetch}
          errorMessage="No pudimos cargar los interesados"
          columnFilters={grid.columnFilters}
          onColumnFiltersChange={(columnFilters) => update({ columnFilters })}
          sorting={grid.sorting}
          onSortingChange={(sorting) => update({ sorting })}
          facets={gridFacets}
          pagination={{ page: grid.page, totalPages: totalPagesOf(prospects.data), totalCount: prospects.data?.totalElements }}
          onPageChange={(page) => update({ page })}
          onRowClick={(prospect) => setSelectedId(prospect.id)}
          emptyState={
            isFiltered ? (
              <EmptyState
                title="Ningún interesado coincide"
                description="Probá con otros filtros o borrá la búsqueda."
                action={<Button variant="outline" className="max-md:h-11" onClick={clearFilters}>Limpiar todos los filtros</Button>}
              />
            ) : (
              <EmptyState icon="🙋" title="Todavía no hay interesados" description="Cuando se registre un interesado va a aparecer acá." />
            )
          }
        />
      </Card>
      <ProspectPanel
        prospect={selected}
        assignees={assignees}
        canManage={canManage}
        currentPersonId={currentPersonId}
        onClose={() => setSelectedId(null)}
      />
    </PageContainer>
  );
}
