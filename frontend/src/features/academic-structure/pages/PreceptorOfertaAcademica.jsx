import { useMemo, useState } from 'react';
import { useRoleBasePath } from '@/features/academic-structure/hooks/useRoleBasePath';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { Plus } from 'lucide-react';
import { PageContainer } from '@/components/PageContainer';
import { Buscador } from '@/components/Buscador';
import { Button } from '@/components/ui/button';
import { StatusPill } from '@/components/StatusPill';
import { EmptyState } from '@/components/EmptyState';
import { KpiFilterChip } from '@/components/KpiFilterChip';
import { KpiSegmentedGroup } from '@/components/KpiSegmentedGroup';
import { DataTable } from '@/components/table/DataTable';
import { useProgramas, useCursos } from '@/hooks/useCatalogo';
import { useCiclos } from '@/features/academic-structure/hooks/useCiclos';
import { formatCourseDuration } from '@/lib/courseDuration';
import { categoryLabel } from '@/features/academic-structure/lib/categoryOptions';

const TABS = [
  { id: 'carreras', label: 'Carreras' },
  { id: 'cursos', label: 'Cursos' },
];

const CICLO_STATUS_CONFIG = {
  DRAFT: { label: 'En construcción', tone: 'neutral' },
  PENDING_APPROVAL: { label: 'En revisión', tone: 'warning' },
  APPROVED: { label: 'Aprobado', tone: 'success' },
  REJECTED: { label: 'Rechazado', tone: 'danger' },
  CLOSED: { label: 'Cerrado', tone: 'neutral' },
};

const ACTIVE_CYCLE_STATUSES = ['APPROVED', 'PENDING_APPROVAL', 'DRAFT'];

function findActiveCycle(cycles, key, id) {
  return cycles
    ?.filter((cycle) => cycle[key] === id && ACTIVE_CYCLE_STATUSES.includes(cycle.status))
    .sort((a, b) => String(b.createdAt).localeCompare(String(a.createdAt)))[0];
}

const NO_CYCLE_LABEL = 'Sin ciclo';

function OfferStatusPill({ cycle, failed }) {
  if (failed) return <StatusPill tone="neutral">Ciclo no disponible</StatusPill>;
  if (!cycle) return <span className="text-ink-faint">—</span>;
  const config = CICLO_STATUS_CONFIG[cycle.status] ?? { label: cycle.status, tone: 'neutral' };
  return <StatusPill tone={config.tone}>{config.label}</StatusPill>;
}

function statusLabel(cycle, failed) {
  if (failed) return 'Ciclo no disponible';
  if (!cycle) return NO_CYCLE_LABEL;
  return CICLO_STATUS_CONFIG[cycle.status]?.label ?? cycle.status;
}

function buildColumns(nameHeader) {
  return [
    {
      id: 'name',
      header: nameHeader,
      accessorFn: (row) => row.name,
      meta: { cardTitle: true, rowHeader: true, filterable: true, filterType: 'text', filterTitle: nameHeader },
      cell: ({ row }) => <span className="font-semibold text-ink">{row.original.name}</span>,
    },
    {
      id: 'category',
      header: 'Categoría',
      accessorFn: (row) => row.categoryLabel,
      meta: { filterable: true, filterTitle: 'Categoría', cardBlock: true },
      cell: ({ row }) => <span className="text-ink-soft">{row.original.categoryLabel}</span>,
    },
    {
      id: 'duration',
      header: 'Duración',
      accessorFn: (row) => row.durationLabel,
      sortingFn: (a, b) => a.original.durationSort - b.original.durationSort,
      meta: { filterable: true, filterTitle: 'Duración', cardBlock: true },
      cell: ({ row }) => <span className="text-ink-soft">{row.original.durationLabel}</span>,
    },
    {
      id: 'status',
      header: 'Estado',
      accessorFn: (row) => row.statusLabel,
      meta: { filterable: true, filterTitle: 'Estado', cardBlock: true },
      cell: ({ row }) => <OfferStatusPill cycle={row.original.cycle} failed={row.original.cycleFailed} />,
    },
  ];
}

function programRow(program, cycles, cyclesFailed) {
  const cycle = findActiveCycle(cycles, 'programId', program.id);
  return {
    id: program.id,
    name: program.name,
    categoryLabel: categoryLabel(program.area),
    durationSort: program.totalYears ?? 0,
    durationLabel: `${program.totalYears} ${program.totalYears === 1 ? 'año' : 'años'}`,
    cycle,
    cycleFailed: cyclesFailed,
    statusLabel: statusLabel(cycle, cyclesFailed),
  };
}

function courseRow(course, cycles, cyclesFailed) {
  const cycle = findActiveCycle(cycles, 'courseId', course.id);
  return {
    id: course.id,
    name: course.name,
    categoryLabel: categoryLabel(course.area),
    durationSort: course.durationMonths ?? 0,
    durationLabel: formatCourseDuration(course.durationMonths),
    cycle,
    cycleFailed: cyclesFailed,
    statusLabel: statusLabel(cycle, cyclesFailed),
  };
}

export function PreceptorOfertaAcademica() {
  const basePath = useRoleBasePath();
  const navigate = useNavigate();
  const [searchParams, setSearchParams] = useSearchParams();
  const tabDesdeUrl = searchParams.get('tab');
  const tabInicial = TABS.find((t) => t.id === tabDesdeUrl) ? tabDesdeUrl : 'carreras';
  const [tabActivo, setTabActivo] = useState(tabInicial);
  const [busqueda, setBusqueda] = useState('');

  function handleTabChange(tab) {
    setTabActivo(tab);
    setBusqueda('');
    setSearchParams((prev) => { prev.set('tab', tab); return prev; }, { replace: true });
  }

  const programas = useProgramas();
  const cursos = useCursos();
  const { data: ciclos, isError: ciclosFailed } = useCiclos({});

  const programRows = useMemo(() => (programas.data ?? []).map((p) => programRow(p, ciclos, ciclosFailed)), [programas.data, ciclos, ciclosFailed]);
  const courseRows = useMemo(() => (cursos.data ?? []).map((c) => courseRow(c, ciclos, ciclosFailed)), [cursos.data, ciclos, ciclosFailed]);
  const columns = useMemo(() => buildColumns(tabActivo === 'carreras' ? 'Carrera' : 'Curso'), [tabActivo]);

  const showingPrograms = tabActivo === 'carreras';
  const query = showingPrograms ? programas : cursos;
  const rows = (showingPrograms ? programRows : courseRows).filter((row) =>
    row.name.toLowerCase().includes(busqueda.trim().toLowerCase()),
  );
  const counts = { carreras: programRows.length, cursos: courseRows.length };
  const detailPath = showingPrograms ? 'carreras' : 'cursos';
  const directorAction = showingPrograms
    ? { label: 'Nueva carrera', to: '/director/gestion-academica/carreras/nueva' }
    : { label: 'Nuevo curso', to: '/director/gestion-academica/cursos/nueva' };
  const primaryAction = basePath === '/director'
    ? directorAction
    : { label: 'Iniciar alta de ciclo', to: `${basePath}/oferta-academica/nuevo-ciclo` };

  return (
    <PageContainer
      title="Oferta académica"
      description="Carreras y cursos que ofrece el instituto, y sus ciclos."
      action={
        <Button variant="primary" className="max-sm:w-full" onClick={() => navigate(primaryAction.to)}>
          <Plus className="mr-1.5 h-4 w-4" />
          {primaryAction.label}
        </Button>
      }
    >
      <div className="flex flex-col gap-3">
        <KpiSegmentedGroup label="Tipo de oferta">
          {TABS.map((tab) => (
            <KpiFilterChip
              key={tab.id}
              variant="segmented"
              label={tab.label}
              count={counts[tab.id]}
              pressed={tabActivo === tab.id}
              onClick={() => handleTabChange(tab.id)}
            />
          ))}
        </KpiSegmentedGroup>
        <Buscador
          ariaLabel={showingPrograms ? 'Buscar carrera' : 'Buscar curso'}
          placeholder={showingPrograms ? 'Buscar carrera…' : 'Buscar curso…'}
          value={busqueda}
          onChange={setBusqueda}
        />
        <DataTable
          key={tabActivo}
          columns={columns}
          data={rows}
          getRowId={(row) => String(row.id)}
          isLoading={query.isLoading}
          isError={query.isError}
          onRetry={query.refetch}
          errorMessage={showingPrograms ? 'No pudimos cargar las carreras' : 'No pudimos cargar los cursos'}
          caption={showingPrograms ? 'Carreras' : 'Cursos'}
          minWidth={640}
          onRowClick={(row) => navigate(`${basePath}/oferta-academica/${detailPath}/${row.id}`)}
          emptyState={
            <EmptyState
              title={showingPrograms ? 'No se encontraron carreras.' : 'No se encontraron cursos.'}
              className="py-8"
            />
          }
        />
      </div>
    </PageContainer>
  );
}
