import { useMemo, useState } from 'react';
import { DoorOpen, Plus } from 'lucide-react';
import { EmptyState } from '@/components/EmptyState';
import { PageContainer } from '@/components/PageContainer';
import { StatusPill } from '@/components/StatusPill';
import { KpiFilterChip } from '@/components/KpiFilterChip';
import { KpiSegmentedGroup } from '@/components/KpiSegmentedGroup';
import { DataTable } from '@/components/table/DataTable';
import { TableToolbar } from '@/components/table/TableToolbar';
import { Button } from '@/components/ui/button';
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select';
import { ClassroomSheet } from '@/features/academic-structure/components/ClassroomSheet';
import { useClassrooms } from '@/features/academic-structure/hooks/useClassrooms';
import { useAllTerms } from '@/features/academic-structure/hooks/useTerms';
import {
  CLASSROOM_STATUS_FILTERS,
  classroomCounts,
  filterClassrooms,
} from '@/features/academic-structure/lib/classrooms';

const PAGE_DESCRIPTION = 'Aulas del instituto y su capacidad.';

function buildColumns() {
  return [
    {
      id: 'name',
      header: 'Aula',
      accessorKey: 'name',
      meta: { cardTitle: true },
      cell: ({ row }) => <span className="font-semibold text-ink">{row.original.name}</span>,
    },
    {
      id: 'capacity',
      header: 'Capacidad',
      accessorKey: 'capacity',
      meta: { align: 'right' },
    },
    {
      id: 'sections',
      header: 'Comisiones',
      accessorFn: (classroom) => classroom.activeSectionCount ?? 0,
      meta: { align: 'right' },
    },
    {
      id: 'status',
      header: 'Estado',
      accessorKey: 'status',
      cell: ({ row }) =>
        row.original.status === 'ACTIVE' ? <StatusPill tone="success">Activa</StatusPill> : <StatusPill tone="neutral">Inactiva</StatusPill>,
    },
  ];
}

function CreateClassroomButton({ onClick, variant = 'primary' }) {
  return (
    <Button type="button" variant={variant} onClick={onClick}>
      <Plus />
      Nueva aula
    </Button>
  );
}

export function Classrooms() {
  const { data: classrooms, isLoading, isError, refetch } = useClassrooms({ includeInactive: true });
  const { data: terms } = useAllTerms();
  const [status, setStatus] = useState('ACTIVE');
  const [query, setQuery] = useState('');
  const [sheet, setSheet] = useState(null);

  const activeTerms = useMemo(() => (terms ?? []).filter((term) => term.status === 'ACTIVE'), [terms]);
  const [termId, setTermId] = useState(null);
  const currentTerm = activeTerms.find((term) => term.id === termId) ?? activeTerms[0] ?? null;

  const counts = classroomCounts(classrooms ?? []);
  const needle = query.trim().toLowerCase();
  const rows = useMemo(
    () => filterClassrooms(classrooms ?? [], status).filter((classroom) => classroom.name.toLowerCase().includes(needle)),
    [classrooms, status, needle],
  );
  const columns = useMemo(() => buildColumns(), []);
  const hasAny = (classrooms ?? []).length > 0;

  const emptyState = !hasAny ? (
    <EmptyState
      icon={DoorOpen}
      title="Todavía no hay aulas"
      description="Cargá la primera aula para poder asignarla a las comisiones."
      action={<CreateClassroomButton variant="outline" onClick={() => setSheet({ classroom: null })} />}
    />
  ) : needle ? (
    <EmptyState variant="filtered" title="Ninguna aula coincide" description="Probá con otro nombre o cambiá el estado." onClearFilters={() => setQuery('')} />
  ) : status === 'INACTIVE' ? (
    <EmptyState variant="filtered" icon={DoorOpen} title="No hay aulas inactivas" description="Las aulas que desactives aparecen acá." />
  ) : (
    <EmptyState variant="filtered" title="Ninguna aula coincide" description="Probá con otro nombre o cambiá el estado." onClearFilters={() => setStatus('ALL')} />
  );

  return (
    <PageContainer
      title="Aulas"
      description={PAGE_DESCRIPTION}
      action={<CreateClassroomButton onClick={() => setSheet({ classroom: null })} />}
    >
      <div className="flex flex-col gap-3">
        {currentTerm && (
          <p className="text-size-12 text-ink-faint">
            Período vigente:{' '}
            {activeTerms.length > 1 ? (
              <Select value={String(currentTerm.id)} onValueChange={(value) => setTermId(Number(value))}>
                <SelectTrigger aria-label="Período vigente" className="inline-flex h-7 w-auto text-size-12">
                  <SelectValue />
                </SelectTrigger>
                <SelectContent>
                  {activeTerms.map((term) => (
                    <SelectItem key={term.id} value={String(term.id)}>
                      {term.description} {term.year}
                    </SelectItem>
                  ))}
                </SelectContent>
              </Select>
            ) : (
              `${currentTerm.description} ${currentTerm.year}`
            )}
          </p>
        )}
        <KpiSegmentedGroup label="Estado del aula">
          {CLASSROOM_STATUS_FILTERS.map((filter) => (
            <KpiFilterChip
              key={filter.id}
              variant="segmented"
              label={filter.label}
              count={counts[filter.id]}
              pressed={status === filter.id}
              onClick={() => setStatus(filter.id)}
            />
          ))}
        </KpiSegmentedGroup>
        <TableToolbar
          search={query}
          onSearchChange={setQuery}
          searchLabel="Buscar aula"
          searchPlaceholder="Buscar aula"
          activeFilters={needle ? 1 : 0}
          onClearFilters={() => setQuery('')}
        />
        <DataTable
          compact
          columns={columns}
          data={rows}
          getRowId={(classroom) => String(classroom.id)}
          isLoading={isLoading}
          isError={isError}
          onRetry={refetch}
          errorMessage="No pudimos cargar las aulas."
          caption="Aulas"
          minWidth={560}
          onRowClick={(classroom) => setSheet({ classroom })}
          emptyState={emptyState}
        />
      </div>
      {sheet && (
        <ClassroomSheet
          key={sheet.classroom?.id ?? 'new'}
          classroom={sheet.classroom}
          classrooms={classrooms ?? []}
          termId={currentTerm?.id ?? null}
          onClose={() => setSheet(null)}
          onOpenClassroom={(classroom) => setSheet({ classroom })}
        />
      )}
    </PageContainer>
  );
}
