import { CircleCheck } from 'lucide-react';
import { useCallback, useMemo } from 'react';
import { useNavigate } from 'react-router-dom';
import { Button } from '@/components/ui/button';
import { Checkbox } from '@/components/ui/checkbox';
import { toast } from '@/components/ui/toast-store';
import { Card } from '@/components/Card';
import { EmptyState } from '@/components/EmptyState';
import { LoadErrorState } from '@/components/LoadErrorState';
import { PageContainer } from '@/components/PageContainer';
import { StatusPill } from '@/components/StatusPill';
import { DataTable } from '@/components/table/DataTable';
import { TableToolbar } from '@/components/table/TableToolbar';
import { countActiveFilters } from '@/components/table/filterState';
import { describeError } from '@/api/describeError';
import { formatearFecha } from '@/lib/comisiones';
import { useMyPermissions } from '@/hooks/useMyPermissions';
import { CrmNoAccess } from '@/features/crm/components/CrmNoAccess';
import { useReviewBasePath } from '@/features/enrollment/hooks/useReviewBasePath';
import {
  CRM_PAGE_SIZE,
  useCompleteProspectTask,
  useMyProspectTaskFacets,
  useMyProspectTasks,
} from '@/features/crm/hooks/useProspectCrm';
import { useGridUrlState } from '@/features/crm/hooks/useGridUrlState';
import {
  TASK_GRID_COLUMNS,
  TASK_GRID_DEFAULTS,
  buildTaskListParams,
  buildTaskParams,
  toTaskFacets,
} from '@/features/crm/lib/prospectGrid';
import { totalPagesOf } from '@/features/crm/lib/prospectCrm';

const MANAGE_PERMISSION = 'enrollment.manage_prospects';

function todayIso() {
  return new Date().toLocaleDateString('en-CA');
}

function DuePill({ task }) {
  if (task.overdue) return <StatusPill tone="danger">Vencida · {formatearFecha(task.dueDate)}</StatusPill>;
  if (task.dueDate === todayIso()) return <StatusPill tone="warning">Hoy</StatusPill>;
  return <StatusPill tone="neutral">{formatearFecha(task.dueDate)}</StatusPill>;
}

function buildColumns({ canManage, completing, onDone, onOpen }) {
  return [
    {
      id: 'done',
      header: '',
      enableSorting: false,
      meta: { cardAction: true, headerClassName: 'w-12' },
      cell: ({ row }) => (
        <label className="flex min-h-11 items-center gap-2 text-size-13 text-ink md:min-h-0">
          <Checkbox
            className="relative before:absolute before:-inset-3.5 before:content-['']"
            aria-label={`Marcar como hecha: ${row.original.description}`}
            checked={row.original.status === 'DONE'}
            disabled={!canManage || completing}
            onCheckedChange={() => onDone(row.original)}
          />
          <span className="md:sr-only">Marcar como hecha</span>
        </label>
      ),
    },
    {
      id: 'description',
      header: 'Tarea',
      accessorFn: (task) => task.description,
      meta: { cardTitle: true, filterable: true, filterType: 'text', filterTitle: 'tarea', headerClassName: 'min-w-[220px]' },
      cell: ({ row }) => <span className="whitespace-normal text-size-14 font-medium text-ink">{row.original.description}</span>,
    },
    {
      id: 'prospectName',
      header: 'Interesado',
      accessorFn: (task) => task.prospectName,
      meta: { filterable: true, filterType: 'text', filterTitle: 'interesado' },
      cell: ({ row }) => <span className="text-size-13 text-ink-soft">{row.original.prospectName}</span>,
    },
    {
      id: 'dueDate',
      header: 'Vence',
      accessorFn: (task) => task.dueDate,
      meta: { filterable: true, filterTitle: 'vencimiento', keepOrder: true },
      cell: ({ row }) => <DuePill task={row.original} />,
    },
    {
      id: 'open',
      header: '',
      enableSorting: false,
      meta: { cardAction: true },
      cell: ({ row }) => (
        <Button type="button" variant="outline" size="sm" className="max-md:h-11" onClick={() => onOpen(row.original)}>
          Abrir
        </Button>
      ),
    },
  ];
}

export function MisTareas() {
  const navigate = useNavigate();
  const basePath = useReviewBasePath();
  const { permissionCodes } = useMyPermissions();
  const canManage = permissionCodes?.has(MANAGE_PERMISSION) ?? false;
  const { grid, update } = useGridUrlState(TASK_GRID_COLUMNS, TASK_GRID_DEFAULTS);
  const tasks = useMyProspectTasks(buildTaskListParams(grid, CRM_PAGE_SIZE));
  const facets = useMyProspectTaskFacets(buildTaskParams(grid));
  const complete = useCompleteProspectTask();

  const markDone = useCallback(
    async (task) => {
      try {
        await complete.mutateAsync(task.id);
        toast.success('Tarea marcada como hecha');
      } catch (e) {
        toast.error(describeError(e).message);
      }
    },
    [complete],
  );

  const open = useCallback(
    (task) => navigate(`${basePath}/crm/interesados?open=${task.studentId}&name=${encodeURIComponent(task.prospectName ?? '')}`),
    [navigate, basePath],
  );

  const columns = useMemo(
    () => buildColumns({ canManage, completing: complete.isPending, onDone: markDone, onOpen: open }),
    [canManage, complete.isPending, markDone, open],
  );
  const gridFacets = useMemo(() => toTaskFacets(facets.data), [facets.data]);
  const activeFilters = countActiveFilters(grid.columnFilters);
  const isFiltered = Boolean(grid.search.trim() || activeFilters);
  const changeSearch = useCallback((value) => update({ search: value, page: 1 }), [update]);
  const clearFilters = useCallback(() => update({ columnFilters: [], search: '', page: 1 }), [update]);
  const forbidden = tasks.isError && !tasks.data && tasks.error?.status === 403;

  return (
    <PageContainer title="Mis tareas" description="Solo las que te asignaron a vos">
      <Card className="flex flex-col gap-3 p-3 md:p-4">
        {forbidden ? (
          <CrmNoAccess />
        ) : (
          <>
            <TableToolbar
              search={grid.search}
              onSearchChange={changeSearch}
              searchLabel="Buscar tareas"
              searchPlaceholder="Buscar por tarea o interesado"
              activeFilters={activeFilters}
              onClearFilters={clearFilters}
            />
            {tasks.isError && !tasks.data ? (
              <LoadErrorState bare error={tasks.error} onRetry={tasks.refetch} resource="tus tareas" />
            ) : (
              <DataTable
                manual
                compact
                className="w-full"
                caption="Mis tareas"
                columns={columns}
                data={tasks.data?.items}
                getRowId={(task) => String(task.id)}
                minWidth={760}
                isLoading={tasks.isLoading}
                isFetching={tasks.isFetching && !tasks.isLoading}
                isError={tasks.isError}
                onRetry={tasks.refetch}
                errorMessage="No pudimos cargar tus tareas"
                columnFilters={grid.columnFilters}
                onColumnFiltersChange={(columnFilters) => update({ columnFilters })}
                sorting={grid.sorting}
                onSortingChange={(sorting) => update({ sorting })}
                facets={gridFacets}
                pagination={{ page: grid.page, totalPages: totalPagesOf(tasks.data), totalCount: tasks.data?.totalElements }}
                onPageChange={(page) => update({ page })}
                onRowClick={open}
                emptyState={
                  isFiltered ? (
                    <EmptyState
                      title="Ninguna tarea coincide"
                      description="Probá con otros filtros o borrá la búsqueda."
                      action={<Button variant="outline" className="max-md:h-11" onClick={clearFilters}>Limpiar todos los filtros</Button>}
                    />
                  ) : (
                    <EmptyState icon={CircleCheck} title="No tenés tareas" description="Las tareas nuevas aparecen acá apenas se asignan." />
                  )
                }
              />
            )}
          </>
        )}
      </Card>
    </PageContainer>
  );
}
