import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Buscador } from '@/components/Buscador';
import { EmptyState } from '@/components/EmptyState';
import { KpiFilterChip } from '@/components/KpiFilterChip';
import { KpiSegmentedGroup } from '@/components/KpiSegmentedGroup';
import { ProgressBar } from '@/components/ProgressBar';
import { StatusPill } from '@/components/StatusPill';
import { DataTable } from '@/components/table/DataTable';
import { CourseWarningsTip } from '@/features/academic-structure/components/CourseWarningsTip';
import { useCiclos, useCycleOccupancies } from '@/features/academic-structure/hooks/useCiclos';
import { useCourses } from '@/features/academic-structure/hooks/useCourses';
import { COURSE_WARNINGS, buildCourseRows, isOccupiable, liveCourseCycles } from '@/features/academic-structure/lib/courseListing';
import { useActiveRole } from '@/hooks/useActiveRole';
import { useMyModules } from '@/hooks/useMyModules';
import { formatearFecha } from '@/lib/comisiones';
import { matchesSearch } from '@/lib/catalog';

const NO_WARNINGS = 'Sin avisos';
const SEGMENTS = [
  { id: 'all', label: 'Todos', matches: () => true },
  { id: 'warnings', label: 'Con avisos', matches: (row) => row.warnings.length > 0 },
];

const warningSummary = (row) =>
  [...new Set(row.warnings.map(({ kind }) => COURSE_WARNINGS[kind]))].join(', ') || NO_WARNINGS;

function buildColumns(detailPath) {
  return [
    {
      id: 'name',
      header: 'Curso',
      accessorFn: (row) => row.name,
      meta: { cardTitle: true, rowHeader: true, filterable: true, filterType: 'text', filterTitle: 'Curso' },
      cell: ({ row }) => (
        <span className="flex flex-wrap items-center gap-2">
          <span className="font-semibold text-ink">{row.original.name}</span>
          {row.original.status === 'INACTIVE' && <StatusPill tone="neutral">Inactivo</StatusPill>}
        </span>
      ),
    },
    {
      id: 'cycleCount',
      header: 'Comisiones',
      accessorFn: (row) => row.cycleCount,
      meta: { align: 'right' },
      cell: ({ row }) => <span className="tabular-nums text-ink">{row.original.cycleCount}</span>,
    },
    {
      id: 'nextStart',
      header: 'Próximo inicio',
      accessorFn: (row) => row.nextStart ?? '',
      cell: ({ row }) => <span className="tabular-nums text-ink">{formatearFecha(row.original.nextStart) ?? '—'}</span>,
    },
    {
      id: 'occupancy',
      header: 'Ocupación',
      accessorFn: (row) => row.occupancy ?? -1,
      cell: ({ row }) =>
        row.original.occupancy == null ? (
          <span className="text-ink-faint">—</span>
        ) : (
          <ProgressBar value={row.original.occupancy} ariaLabel={`Ocupación de ${row.original.name}`} className="w-28" />
        ),
    },
    {
      id: 'warnings',
      header: 'Avisos',
      enableSorting: false,
      accessorFn: warningSummary,
      meta: { filterable: true, filterTitle: 'Avisos' },
      cell: ({ row }) =>
        row.original.warnings.length ? (
          <CourseWarningsTip
            courseName={row.original.name}
            warnings={row.original.warnings}
            detailPath={detailPath(row.original.id)}
          />
        ) : (
          <span className="text-ink-faint">—</span>
        ),
    },
  ];
}

export function CourseListingTable({ detailPath, emptyAction }) {
  const navigate = useNavigate();
  const { roleBase } = useActiveRole();
  const { billingMode } = useMyModules();
  const courses = useCourses();
  const cycles = useCiclos({});
  const [search, setSearch] = useState('');
  const [segmentId, setSegmentId] = useState(SEGMENTS[0].id);

  const occupiableIds = liveCourseCycles(cycles.data ?? []).filter(isOccupiable).map((cycle) => cycle.id);
  const occupancies = useCycleOccupancies(occupiableIds);
  const rows = buildCourseRows({
    courses: courses.data ?? [],
    cycles: cycles.data ?? [],
    occupancies,
    checkPrices: billingMode === 'FULL' && roleBase !== 'preceptor',
  });
  const segment = SEGMENTS.find((option) => option.id === segmentId);
  const visible = rows.filter((row) => segment.matches(row) && matchesSearch(row.name, search));

  return (
    <div className="flex flex-col gap-3">
      <Buscador ariaLabel="Buscar curso" placeholder="Buscar curso…" value={search} onChange={setSearch} />
      <KpiSegmentedGroup label="Avisos de los cursos">
        {SEGMENTS.map((option) => (
          <KpiFilterChip
            key={option.id}
            variant="segmented"
            label={option.label}
            count={rows.filter(option.matches).length}
            pressed={segmentId === option.id}
            onClick={() => setSegmentId(option.id)}
          />
        ))}
      </KpiSegmentedGroup>
      <DataTable
        columns={buildColumns(detailPath)}
        data={visible}
        getRowId={(row) => String(row.id)}
        isLoading={courses.isLoading || cycles.isLoading}
        isError={courses.isError || cycles.isError}
        onRetry={() => {
          courses.refetch();
          cycles.refetch();
        }}
        errorMessage="No pudimos cargar los cursos"
        caption="Cursos"
        minWidth={720}
        pageSize={10}
        initialSorting={[{ id: 'name', desc: false }]}
        onRowClick={(row) => navigate(detailPath(row.id))}
        emptyState={
          rows.length ? (
            <EmptyState variant="filtered" title="Ningún curso coincide" className="py-8" />
          ) : (
            <EmptyState title="Todavía no hay cursos" action={emptyAction} className="py-8" />
          )
        }
      />
    </div>
  );
}
