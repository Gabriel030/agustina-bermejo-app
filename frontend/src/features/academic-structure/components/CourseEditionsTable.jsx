import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { EmptyState } from '@/components/EmptyState';
import { KpiFilterChip } from '@/components/KpiFilterChip';
import { KpiSegmentedGroup } from '@/components/KpiSegmentedGroup';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Skeleton } from '@/components/Skeleton';
import { StatusPill } from '@/components/StatusPill';
import { Button } from '@/components/ui/button';
import { DataTable } from '@/components/table/DataTable';
import { TableToolbar } from '@/components/table/TableToolbar';
import { useCiclos, useCycleOccupancy } from '@/features/academic-structure/hooks/useCiclos';
import { EDITION_PHASES, EDITION_SEGMENTS, editionCode, editionPhase } from '@/features/academic-structure/lib/courseEditions';
import { useScreenLink } from '@/hooks/useScreenLink';
import { formatearFecha } from '@/lib/comisiones';
import { TEACHING_MODE_LABELS } from '@/lib/teachingMode';

const NO_PRECEPTOR = 'Sin preceptor';
const preceptorText = (cycle) => (cycle.preceptorNames?.length ? cycle.preceptorNames.join(', ') : NO_PRECEPTOR);
const modeText = (cycle) => TEACHING_MODE_LABELS[cycle.teachingMode] ?? '—';
const editionPath = (cycleId) => ({ search: `?comision=${cycleId}` });

function EnrolledCount({ cycleId }) {
  const { data, isLoading } = useCycleOccupancy(cycleId);
  if (isLoading) return <Skeleton className="ml-auto h-4 w-8 rounded-control" />;
  if (!data) return '—';
  return Math.max(0, ...data.sections.map((section) => section.enrolled));
}

function EditionDetail({ cycle }) {
  const window = [cycle.registrationStart, cycle.registrationEnd].map((value) => formatearFecha(value?.slice(0, 10)) ?? '—');
  const facts = [
    ['Último día de cursada', formatearFecha(cycle.endDate) ?? '—'],
    ['Inscripción', `${window[0]} al ${window[1]}`],
    ['Cupo', cycle.capacity == null ? '—' : `${cycle.capacity} alumnos`],
    ['Creada por', cycle.createdByName],
  ];
  return (
    <dl className="grid grid-cols-1 gap-x-8 gap-y-3 sm:grid-cols-4">
      {facts.map(([label, value]) => (
        <div key={label} className="min-w-0">
          <dt className="text-size-12 font-semibold text-ink-faint">{label}</dt>
          <dd className="mt-0.5 text-size-13-5 text-ink">{value}</dd>
        </div>
      ))}
    </dl>
  );
}

function buildColumns(locked) {
  return [
    {
      id: 'code',
      header: 'Comisión',
      accessorFn: editionCode,
      meta: { cardTitle: true },
      cell: ({ row }) =>
        locked ? (
          <span className="font-semibold text-ink">{editionCode(row.original)}</span>
        ) : (
          <Link to={editionPath(row.original.id)} className="font-semibold text-ink hover:text-primary">
            {editionCode(row.original)}
          </Link>
        ),
    },
    {
      id: 'startDate',
      header: 'Inicio',
      accessorFn: (cycle) => cycle.startDate ?? '',
      cell: ({ row }) => <span className="tabular-nums text-ink">{formatearFecha(row.original.startDate) ?? '—'}</span>,
    },
    {
      id: 'teachingMode',
      header: 'Modalidad',
      accessorFn: modeText,
      meta: { filterable: true, filterTitle: 'Modalidad' },
      cell: ({ row }) => <span className="text-ink">{modeText(row.original)}</span>,
    },
    {
      id: 'enrolled',
      header: 'Inscriptos',
      enableSorting: false,
      meta: { align: 'right' },
      cell: ({ row }) => (
        <span className="tabular-nums text-ink">
          <EnrolledCount cycleId={row.original.id} />
        </span>
      ),
    },
    {
      id: 'phase',
      header: 'Estado',
      accessorFn: (cycle) => EDITION_PHASES[editionPhase(cycle)]?.label ?? cycle.status,
      cell: ({ row }) => {
        const phase = EDITION_PHASES[editionPhase(row.original)];
        return <StatusPill tone={phase?.tone ?? 'neutral'}>{phase?.label ?? row.original.status}</StatusPill>;
      },
    },
    {
      id: 'preceptor',
      header: 'Preceptor',
      accessorFn: preceptorText,
      meta: { filterable: true, filterTitle: 'Preceptor' },
      cell: ({ row }) => <span className="text-ink">{preceptorText(row.original)}</span>,
    },
  ];
}

export function CourseEditionsTable({ courseId, locked }) {
  const navigate = useNavigate();
  const openPath = useScreenLink()('oferta-academica/nuevo-ciclo', `oferta-academica/nuevo-ciclo?courseId=${courseId}`);
  const [searchParams, setSearchParams] = useSearchParams();
  const { data, isLoading, isError, error, refetch } = useCiclos({ courseId });
  const segment = EDITION_SEGMENTS.find((option) => option.id === searchParams.get('estado')) ?? EDITION_SEGMENTS[0];
  const search = searchParams.get('q') ?? '';

  function setParam(name, value) {
    setSearchParams(
      (current) => {
        const next = new URLSearchParams(current);
        if (value) next.set(name, value);
        else next.delete(name);
        return next;
      },
      { replace: true },
    );
  }

  const cycles = (data ?? []).map((cycle) => ({ cycle, phase: editionPhase(cycle) }));
  const term = search.trim().toLowerCase();
  const rows = cycles
    .filter(({ cycle, phase }) => segment.matches(phase) && editionCode(cycle).toLowerCase().includes(term))
    .map(({ cycle }) => cycle);
  const hasCycles = cycles.length > 0;

  return (
    <section aria-labelledby="course-editions-title" className="flex flex-col gap-3">
      <h2 id="course-editions-title" className="font-heading text-size-16 font-semibold text-ink">Comisiones</h2>
      {isError ? (
        <LoadErrorState error={error} onRetry={refetch} resource="las comisiones" />
      ) : !isLoading && !hasCycles ? (
        <EmptyState
          title="Todavía no tiene comisiones"
          description={openPath ? undefined : 'Las abre Preceptoría o Dirección.'}
          action={openPath && (locked ? (
            <Button variant="outline" disabled>Abrir la primera comisión</Button>
          ) : (
            <Button asChild variant="outline">
              <Link to={openPath}>Abrir la primera comisión</Link>
            </Button>
          ))}
        />
      ) : (
        <>
          <TableToolbar
            search={search}
            onSearchChange={(value) => setParam('q', value)}
            searchLabel="Buscar comisión"
            searchPlaceholder="Buscar por código"
          />
          <KpiSegmentedGroup label="Estado de la comisión">
            {EDITION_SEGMENTS.map((option) => (
              <KpiFilterChip
                key={option.id}
                variant="segmented"
                label={option.label}
                count={cycles.filter(({ phase }) => option.matches(phase)).length}
                pressed={segment.id === option.id}
                onClick={() => setParam('estado', option.id === EDITION_SEGMENTS[0].id ? null : option.id)}
              />
            ))}
          </KpiSegmentedGroup>
          <DataTable
            columns={buildColumns(locked)}
            data={rows}
            getRowId={(cycle) => String(cycle.id)}
            isLoading={isLoading}
            onRowClick={locked ? undefined : (cycle) => navigate(editionPath(cycle.id))}
            initialSorting={[{ id: 'startDate', desc: true }]}
            pageSize={10}
            expandLabel={(cycle) => `Ver detalle de ${editionCode(cycle)}`}
            renderExpanded={(row) => <EditionDetail cycle={row.original} />}
            minWidth={820}
            emptyState={<EmptyState title="No hay comisiones con esos filtros." />}
          />
        </>
      )}
    </section>
  );
}
