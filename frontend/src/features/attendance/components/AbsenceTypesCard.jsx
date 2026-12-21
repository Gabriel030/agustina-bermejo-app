import { useMemo, useState } from 'react';
import { Plus, Tag } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { Card } from '@/components/Card';
import ConfirmActionDialog from '@/components/ConfirmActionDialog';
import { DataTable } from '@/components/table/DataTable';
import { EmptyState } from '@/components/EmptyState';
import { KpiFilterChip } from '@/components/KpiFilterChip';
import { KpiSegmentedGroup } from '@/components/KpiSegmentedGroup';
import { Notice } from '@/components/Notice';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Skeleton } from '@/components/Skeleton';
import { StatusPill } from '@/components/StatusPill';
import { toast } from '@/components/ui/toast-store';
import { describeError } from '@/api/describeError';
import { AbsenceTypeSheet } from '@/features/attendance/components/AbsenceTypeSheet';
import {
  useAbsenceTypes,
  useCreateAbsenceType,
  useSetAbsenceTypeActive,
  useUpdateAbsenceType,
} from '@/features/attendance/hooks/useAbsenceTypes';
import { countTypes, describeWeight, filterTypes } from '@/features/attendance/lib/absenceTypes';

const FILTERS = [
  { key: 'all', label: 'Todos' },
  { key: 'active', label: 'Activos' },
  { key: 'inactive', label: 'Desactivados' },
];

const COLUMNS = [
  {
    id: 'name',
    header: 'Nombre',
    accessorKey: 'name',
    sortingFn: (a, b) => a.original.name.localeCompare(b.original.name, 'es'),
    meta: { cardTitle: true },
    cell: ({ row }) => <span className="font-semibold text-ink">{row.original.name}</span>,
  },
  {
    id: 'weight',
    header: 'Ponderación',
    accessorFn: (type) => Number(type.weight),
    enableSorting: false,
    cell: ({ row }) => <span className="tabular-nums">{describeWeight(row.original.weight)}</span>,
  },
  {
    id: 'active',
    header: 'Estado',
    accessorFn: (type) => (type.active ? 0 : 1),
    cell: ({ row }) => (
      <StatusPill tone={row.original.active ? 'success' : 'neutral'}>{row.original.active ? 'Activo' : 'Desactivado'}</StatusPill>
    ),
  },
];

export function AbsenceTypesCard() {
  const query = useAbsenceTypes();
  const create = useCreateAbsenceType();
  const update = useUpdateAbsenceType();
  const setActive = useSetAbsenceTypeActive();
  const [filter, setFilter] = useState('all');
  const [editing, setEditing] = useState(null);
  const [creating, setCreating] = useState(false);
  const [toggling, setToggling] = useState(null);
  const [serverError, setServerError] = useState(null);

  const types = useMemo(() => query.data ?? [], [query.data]);
  const counts = countTypes(types);
  const visible = filterTypes(types, filter);
  const sheetOpen = creating || editing !== null;
  const saving = create.isPending || update.isPending;

  function closeSheet() {
    setCreating(false);
    setEditing(null);
    setServerError(null);
  }

  async function submit(values) {
    setServerError(null);
    try {
      if (editing) await update.mutateAsync({ id: editing.id, ...values });
      else await create.mutateAsync(values);
      toast.success(editing ? 'Tipo actualizado' : 'Tipo creado');
      closeSheet();
    } catch (error) {
      setServerError(describeError(error, { fallback: 'No pudimos guardar el tipo. Probá de nuevo.' }).message);
    }
  }

  async function confirmToggle() {
    try {
      await setActive.mutateAsync({ id: toggling.id, active: !toggling.active });
      toast.success(toggling.active ? 'Tipo desactivado' : 'Tipo reactivado');
      setToggling(null);
      closeSheet();
    } catch (error) {
      toast.error(describeError(error, { fallback: 'No pudimos cambiar el estado del tipo.' }).message);
      setToggling(null);
    }
  }

  return (
    <Card className="flex flex-col gap-3 p-4 md:p-5">
      <div className="flex items-start justify-between gap-3">
        <div className="min-w-0">
          <h2 className="font-heading text-size-17 font-semibold text-ink">Tipos de inasistencia</h2>
          <p className="text-size-13 text-ink-soft">Cuánto pesa cada inasistencia en el límite de inasistencias.</p>
        </div>
        <Button type="button" className="shrink-0" onClick={() => setCreating(true)}>
          <Plus className="mr-1.5 size-4" aria-hidden="true" />
          Nuevo
        </Button>
      </div>
      {query.isPending && (
        <div className="flex flex-col gap-2" aria-busy="true" aria-label="Cargando tipos">
          <Skeleton className="h-10 w-full" />
          <Skeleton className="h-10 w-full" />
        </div>
      )}
      {query.isError && <LoadErrorState bare error={query.error} onRetry={() => query.refetch()} resource="los tipos de inasistencia" />}
      {query.data && (
        <>
          {query.data.length <= 1 && (
            <Notice tone="accent" title={query.data.length === 1 ? `Solo existe «${query.data[0].name}»` : 'Todavía no hay tipos'}>
              Creá los demás tipos que use el instituto para poder asignarlos a cada inasistencia.
            </Notice>
          )}
          <KpiSegmentedGroup label="Filtrar por estado">
            {FILTERS.map((option) => (
              <KpiFilterChip
                key={option.key}
                variant="segmented"
                label={option.label}
                count={counts[option.key]}
                pressed={filter === option.key}
                onClick={() => setFilter(option.key)}
              />
            ))}
          </KpiSegmentedGroup>
          <DataTable
            columns={COLUMNS}
            data={visible}
            getRowId={(type) => String(type.id)}
            initialSorting={[{ id: 'name', desc: false }]}
            minWidth={0}
            onRowClick={setEditing}
            emptyState={
              <EmptyState
                variant="filtered"
                icon={Tag}
                title="Nada para mostrar con ese filtro"
                onClearFilters={() => setFilter('all')}
              />
            }
          />
        </>
      )}
      <AbsenceTypeSheet
        open={sheetOpen}
        type={editing}
        onOpenChange={(next) => !next && closeSheet()}
        onSubmit={submit}
        pending={saving}
        serverError={serverError}
        onToggleActive={(type) => setToggling(type)}
      />
      <ConfirmActionDialog
        open={toggling !== null}
        onOpenChange={(next) => !next && setToggling(null)}
        title={toggling?.active ? `¿Desactivar «${toggling?.name}»?` : `¿Reactivar «${toggling?.name}»?`}
        description={
          toggling?.active
            ? 'Hoy: Activo. Nuevo: Desactivado. Deja de ofrecerse al asignar; las inasistencias que ya lo tienen conservan su ponderación y su historial.'
            : 'Hoy: Desactivado. Nuevo: Activo. Vuelve a ofrecerse al asignar un tipo a una inasistencia.'
        }
        confirmLabel={toggling?.active ? 'Desactivar' : 'Reactivar'}
        confirmVariant={toggling?.active ? 'destructive' : 'default'}
        pending={setActive.isPending}
        onConfirm={confirmToggle}
      />
    </Card>
  );
}
