import { useMemo, useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { ChevronRight, GlobeOff, Plus } from 'lucide-react';
import { toast } from '@/components/ui/toast-store';
import ConfirmActionDialog from '@/components/ConfirmActionDialog';
import { PageContainer } from '@/components/PageContainer';
import { Card } from '@/components/Card';
import { Tabs, TabsList, TabsTrigger } from '@/components/ui/tabs';
import { Button } from '@/components/ui/button';
import { Buscador } from '@/components/Buscador';
import { KpiFilterChip } from '@/components/KpiFilterChip';
import { KpiSegmentedGroup } from '@/components/KpiSegmentedGroup';
import { StatusPill } from '@/components/StatusPill';
import { ReadOnlyNotice } from '@/components/ReadOnlyNotice';
import { StickyActionBar } from '@/components/StickyActionBar';
import { Skeleton } from '@/components/Skeleton';
import { EmptyState } from '@/components/EmptyState';
import { LoadErrorState } from '@/components/LoadErrorState';
import { DataTable } from '@/components/table/DataTable';
import { useMediaQuery } from '@/hooks/useMediaQuery';
import { useMyPermissions } from '@/hooks/useMyPermissions';
import { matchesSearch } from '@/lib/catalog';
import { TEACHING_MODE_LABELS } from '@/lib/teachingMode';
import { AcademicManagementHome } from '@/features/academic-structure/components/AcademicManagementHome';
import { useSubjects, useSubjectStatusCounts } from '@/features/academic-structure/hooks/useSubjects';
import { periodTypeLabel, useEvaluationSchemes } from '@/features/evaluation';
import { NO_PROGRAM_LABEL, REGIME_LABELS, hasNoEvaluation, regimeOf } from '@/features/academic-structure/lib/subjectBank';
import { SubjectSelectionCheckbox } from '@/features/academic-structure/components/evaluation-assignment/SubjectSelectionCheckbox';
import {
  ASSIGN_SUBJECT_EVALUATION_SCHEME_PERMISSION,
  parseSelectedSubjectIds,
  serializeSelectedSubjectIds,
  toggleSubjectIds,
} from '@/features/academic-structure/lib/subjectEvaluationAssignment';
import { pluralize } from '@/features/academic-structure/lib/preceptorCoverage';
import { usePrograms, useSetProgramCatalogVisibility } from '@/features/academic-structure/hooks/usePrograms';
import { useCourses, useSetCourseCatalogVisibility } from '@/features/academic-structure/hooks/useCourses';

const SUBJECTS_PAGE_SIZE = 10;
const SUBJECTS_COMPACT_PAGE_SIZE = 5;
const ASSIGN_EVALUATION_PATH = '/administrativo/gestion-academica/asignar-evaluacion';

const SUBJECT_TABS = [
  { id: 'ACTIVE', label: 'Activas' },
  { id: 'INACTIVE', label: 'Inactivas' },
  { id: 'DRAFT', label: 'Borrador' },
  { id: 'PENDING_APPROVAL', label: 'Pendientes' },
  { id: 'REJECTED', label: 'Rechazadas' },
];

const EVALUATION_FILTERS = {
  ALL: 'ALL',
  WITHOUT_EVALUATION: 'WITHOUT_EVALUATION',
};

const SUBJECT_STATUS_CONFIG = {
  ACTIVE: { label: 'Activa', tone: 'success' },
  INACTIVE: { label: 'Inactiva', tone: 'neutral' },
  DRAFT: { label: 'Borrador', tone: 'neutral' },
  PENDING_APPROVAL: { label: 'Pendiente', tone: 'warning' },
  REJECTED: { label: 'Rechazada', tone: 'danger' },
};

const PROGRAM_STATUS_CONFIG = {
  ACTIVE: { label: 'Activa', tone: 'success' },
  INACTIVE: { label: 'Inactiva', tone: 'neutral' },
};

const LEVEL_LABELS = {
  UNDERGRADUATE: 'Pregrado',
  BACHELOR: 'De grado',
  GRADUATE: 'Posgrado',
  EXTENSION: 'Extensión',
  DIPLOMA: 'Diplomatura',
};

const COURSE_STATUS_CONFIG = {
  ACTIVE: { label: 'Activo', tone: 'success' },
  INACTIVE: { label: 'Inactivo', tone: 'neutral' },
};

function evaluationCellOf(subject, schemeById) {
  if (hasNoEvaluation(subject)) return <StatusPill tone="warning">Sin evaluación</StatusPill>;
  const scheme = schemeById[subject.evaluationSchemeId];
  return <span className="text-ink-soft">{scheme ? REGIME_LABELS[regimeOf(scheme)] : 'Con evaluación'}</span>;
}

function buildSubjectDataColumns(schemeById) {
  return [
    {
      id: 'code',
      header: 'Código',
      accessorKey: 'code',
      meta: { filterable: true, filterType: 'text', filterTitle: 'Código' },
      cell: ({ row }) => (
        <span className="text-size-12 font-bold uppercase tracking-widest text-ink-faint">{row.original.code}</span>
      ),
    },
    {
      id: 'name',
      header: 'Materia',
      accessorKey: 'name',
      meta: { cardTitle: true, filterable: true, filterType: 'text', filterTitle: 'Materia' },
      cell: ({ row }) => (
        <div className="min-w-0">
          <Link
            to={`/administrativo/gestion-academica/${row.original.id}`}
            className="block truncate text-size-14 font-medium text-ink hover:underline"
          >
            {row.original.name}
          </Link>
          {row.original.status === 'REJECTED' && row.original.rejectionReason && (
            <span className="block truncate text-size-12 text-danger">Motivo: {row.original.rejectionReason}</span>
          )}
        </div>
      ),
    },
    {
      id: 'program',
      header: 'Carrera',
      accessorFn: (subject) => (subject.programNames?.length ? subject.programNames.join(', ') : NO_PROGRAM_LABEL),
      meta: { filterable: true, filterTitle: 'Carrera' },
      cell: ({ row }) =>
        row.original.programNames?.length ? (
          <span className="text-ink-soft">{row.original.programNames.join(', ')}</span>
        ) : (
          <span className="text-ink-faint">{NO_PROGRAM_LABEL}</span>
        ),
    },
{
  id: 'periodType',
  header: 'Tipo',
  accessorFn: (subject) => periodTypeLabel(subject.periodType) ?? '—',
  meta: { filterable: true, filterType: 'select', filterTitle: 'Tipo' },
},
    {
      id: 'weeklyHours',
      header: 'Horas',
      accessorFn: (subject) => (subject.weeklyHours ?? 0) + (subject.weeklyHoursLab ?? 0),
      meta: { align: 'right', filterable: true, filterType: 'select', filterTitle: 'Horas', filterLabel: (value) => `${value} h` },
    },
    {
      id: 'evaluation',
      header: 'Evaluación',
      accessorFn: (subject) => (hasNoEvaluation(subject) ? 'Sin evaluación' : 'Con evaluación'),
      meta: { cardBlock: true },
      cell: ({ row }) => evaluationCellOf(row.original, schemeById),
    },
    {
      id: 'status',
      header: 'Estado',
      accessorKey: 'status',
      meta: {
        filterable: true,
        filterType: 'select',
        filterTitle: 'Estado',
        filterLabel: (value) => SUBJECT_STATUS_CONFIG[value]?.label ?? value,
      },
      cell: ({ row }) => {
        const cfg = SUBJECT_STATUS_CONFIG[row.original.status] ?? { label: row.original.status, tone: 'neutral' };
        return <StatusPill tone={cfg.tone}>{cfg.label}</StatusPill>;
      },
    },
  ];
}

function buildSelectionColumn({ selectedIds, onChange }) {
  return {
    id: 'select',
    header: '',
    enableSorting: false,
    cell: ({ row }) => (
      <SubjectSelectionCheckbox
        label={`Seleccionar ${row.original.name}`}
        checked={selectedIds.includes(row.original.id)}
        onToggle={() => onChange(toggleSubjectIds(selectedIds, [row.original.id]))}
      />
    ),
  };
}

function buildSubjectColumns(schemeById, selection) {
  const dataColumns = buildSubjectDataColumns(schemeById);
  return selection ? [buildSelectionColumn({ selectedIds: selection.selectedIds, onChange: selection.onChange }), ...dataColumns] : dataColumns;
}

function SelectAllSubjectsRow({ selection, visibleIds }) {
  const selectedVisibleCount = visibleIds.filter((id) => selection.selectedIds.includes(id)).length;
  const allVisibleSelected = visibleIds.length > 0 && selectedVisibleCount === visibleIds.length;
  return (
    <div className="flex min-h-11 items-center gap-3 px-1 text-size-13 text-ink-soft">
      <SubjectSelectionCheckbox
        label="Seleccionar todas"
        checked={allVisibleSelected}
        indeterminate={selectedVisibleCount > 0 && !allVisibleSelected}
        onToggle={() => selection.onChange(toggleSubjectIds(selection.selectedIds, visibleIds))}
      />
      <span>Seleccionar todas ({visibleIds.length})</span>
    </div>
  );
}

function SubjectList({ status, search, evaluationFilter, onShowAllEvaluations, navigate, selection }) {
  const { data, isLoading, isError, refetch } = useSubjects(status);
  const schemes = useEvaluationSchemes();
  const isCompactViewport = useMediaQuery('(max-width: 767px)');
  const schemeById = useMemo(() => Object.fromEntries((schemes.data ?? []).map((scheme) => [scheme.id, scheme])), [schemes.data]);
  const columns = useMemo(() => buildSubjectColumns(schemeById, selection), [schemeById, selection]);

  const withEvaluationFilter = (data ?? []).filter(
    (subject) => evaluationFilter === EVALUATION_FILTERS.ALL || hasNoEvaluation(subject),
  );
  const filtered = withEvaluationFilter.filter(
    (s) => !search || matchesSearch(s.name, search) || matchesSearch(s.code, search),
  );

  if (isError) return <LoadErrorState onRetry={refetch} resource="las materias" bare />;

  return (
    <>
      {selection && <SelectAllSubjectsRow selection={selection} visibleIds={filtered.map((subject) => subject.id)} />}
      <DataTable
        columns={columns}
        data={filtered}
        getRowId={(subject) => String(subject.id)}
        isLoading={isLoading}
        onRowClick={(subject) => navigate(`/administrativo/gestion-academica/${subject.id}`)}
        initialSorting={[{ id: 'name', desc: false }]}
        pageSize={isCompactViewport ? SUBJECTS_COMPACT_PAGE_SIZE : SUBJECTS_PAGE_SIZE}
        emptyState={
          evaluationFilter === EVALUATION_FILTERS.WITHOUT_EVALUATION && !search ? (
            <EmptyState
              variant="filtered"
              title="Todas las materias tienen evaluación"
              description="No queda ninguna materia sin evaluación definida en esta categoría."
              action={
                <Button variant="outline" size="sm" onClick={onShowAllEvaluations}>
                  Ver todas las materias
                </Button>
              }
            />
          ) : (
            <EmptyState
              title="Sin resultados"
              description={search ? 'Ninguna materia coincide con la búsqueda.' : 'No hay materias en esta categoría.'}
            />
          )
        }
      />
    </>
  );
}

function SubjectBank({ activeTab, search, onTabChange, navigate, selection, isReadOnly }) {
  const statusCounts = useSubjectStatusCounts(SUBJECT_TABS.map((tab) => tab.id));
  const [evaluationFilter, setEvaluationFilter] = useState(EVALUATION_FILTERS.ALL);
  const subjectsQuery = useSubjects(activeTab);
  const subjects = subjectsQuery.data;
  const allCount = subjects ? subjects.length : '–';
  const withoutEvaluationCount = subjects ? subjects.filter(hasNoEvaluation).length : '–';
  const selectedWithoutEvaluationCount = (subjects ?? []).filter(
    (subject) => selection?.selectedIds.includes(subject.id) && hasNoEvaluation(subject),
  ).length;

  return (
    <div className="flex flex-col gap-3">
      <div className="flex flex-col gap-2">
        <KpiSegmentedGroup label="Filtrar materias por estado">
          {SUBJECT_TABS.map((tab) => (
            <KpiFilterChip
              key={tab.id}
              variant="segmented"
              label={tab.label}
              count={statusCounts[tab.id]}
              pressed={activeTab === tab.id}
              onClick={() => onTabChange(tab.id)}
            />
          ))}
        </KpiSegmentedGroup>
        <KpiSegmentedGroup label="Filtrar materias por evaluación">
          <KpiFilterChip
            variant="segmented"
            label="Todas"
            count={allCount}
            pressed={evaluationFilter === EVALUATION_FILTERS.ALL}
            onClick={() => setEvaluationFilter(EVALUATION_FILTERS.ALL)}
          />
          <KpiFilterChip
            variant="segmented"
            label="Sin evaluación"
            count={withoutEvaluationCount}
            pressed={evaluationFilter === EVALUATION_FILTERS.WITHOUT_EVALUATION}
            onClick={() => setEvaluationFilter(EVALUATION_FILTERS.WITHOUT_EVALUATION)}
          />
        </KpiSegmentedGroup>
      </div>
      {isReadOnly && <ReadOnlyNotice>La evaluación de cada materia la definen Dirección y Administración.</ReadOnlyNotice>}
      <SubjectList
        status={activeTab}
        search={search}
        evaluationFilter={evaluationFilter}
        onShowAllEvaluations={() => setEvaluationFilter(EVALUATION_FILTERS.ALL)}
        navigate={navigate}
        selection={selection}
      />
      {selection && selection.selectedIds.length > 0 && (
        <StickyActionBar
          summary={`${selection.selectedIds.length} ${pluralize(selection.selectedIds.length, 'seleccionada', 'seleccionadas')}`}
          hint={`${selectedWithoutEvaluationCount} sin evaluación`}
        >
          <Button type="button" variant="outline" onClick={() => selection.onChange([])}>
            Quitar selección
          </Button>
          <Button type="button" variant="primary" onClick={selection.onAssign}>
            Asignar evaluación…
          </Button>
        </StickyActionBar>
      )}
    </div>
  );
}

function ProgramRow({ program, navigate }) {
  const cfg = PROGRAM_STATUS_CONFIG[program.status] ?? { label: program.status, tone: 'neutral' };
  const meta = [
    program.level ? LEVEL_LABELS[program.level] : null,
    program.totalYears ? `${program.totalYears} ${program.totalYears === 1 ? 'año' : 'años'}` : null,
  ]
    .filter(Boolean)
    .join(' · ');

  return (
    <Button
      variant="row"
      size="row"
      type="button"
      onClick={() => navigate(`/administrativo/gestion-academica/carreras/${program.id}`)}
      >
      <div className="min-w-0">
        <span className="block truncate text-size-14 font-medium text-ink">{program.name}</span>
        {meta && <span className="text-size-12 text-ink-faint">{meta}</span>}
      </div>
      <div className="flex shrink-0 items-center gap-3">
        <StatusPill tone={cfg.tone}>{cfg.label}</StatusPill>
        <ChevronRight className="h-4 w-4 text-ink-faint" />
      </div>
    </Button>
  );
}

function CourseRow({ course, navigate }) {
  const cfg = COURSE_STATUS_CONFIG[course.status] ?? { label: course.status, tone: 'neutral' };
  const meta = [
    course.teachingMode ? TEACHING_MODE_LABELS[course.teachingMode] : null,
    course.durationMonths ? `${course.durationMonths} meses` : null,
    course.capacity ? `${course.capacity} cupos` : null,
  ]
    .filter(Boolean)
    .join(' · ');

  return (
    <Button
      variant="row"
      size="row"
      type="button"
      onClick={() => navigate(`/administrativo/gestion-academica/cursos/${course.id}`)}
      >
      <div className="min-w-0">
        <span className="block truncate text-size-14 font-medium text-ink">{course.name}</span>
        {meta && <span className="text-size-12 text-ink-faint">{meta}</span>}
      </div>
      <div className="flex shrink-0 items-center gap-3">
        <StatusPill tone={cfg.tone}>{cfg.label}</StatusPill>
        <ChevronRight className="h-4 w-4 text-ink-faint" />
      </div>
    </Button>
  );
}

function PublishedProgramRow({ program, onRetire, isRetiring }) {
  const cfg = PROGRAM_STATUS_CONFIG[program.status] ?? { label: program.status, tone: 'neutral' };
  return (
    <div className="flex w-full items-center justify-between gap-4 rounded-control px-4 py-3 transition-colors hover:bg-row-hover">
      <div className="min-w-0 flex-1">
        <span className="block truncate text-size-14 font-medium text-ink">{program.name}</span>
        <div className="flex items-center gap-2 mt-0.5">
          <StatusPill tone={cfg.tone}>{cfg.label}</StatusPill>
        </div>
      </div>
      <Button
        variant="outline"
        size="sm"
        onClick={() => onRetire(program.id)}
        loading={isRetiring}
        className="shrink-0 text-danger hover:border-danger/50 hover:text-danger"
      >
        <GlobeOff className="mr-1.5 h-3.5 w-3.5" />
        Retirar del catálogo
      </Button>
    </div>
  );
}

function PublishedProgramList({ navigate }) {
  const { data, isLoading, isError, refetch } = usePrograms();
  const retireProgram = useSetProgramCatalogVisibility();

  const published = (data ?? []).filter((p) => p.visibleInCatalog);

  const [toRetire, setToRetire] = useState(null);

  async function handleConfirmRetire() {
    try {
      await retireProgram.mutateAsync({ id: toRetire.id, visible: false });
      toast.success('La carrera fue retirada del catálogo');
      setToRetire(null);
    } catch {
      toast.error('No se pudo retirar la carrera del catálogo.');
    }
  }

  if (isLoading) return <Skeleton rows={4} />;
  if (isError) return <LoadErrorState onRetry={refetch} resource="las carreras" bare />;
  if (!published.length)
    return (
      <EmptyState
        title="Sin carreras publicadas"
        description="No hay carreras publicadas en el catálogo."
        action={
          <Button variant="outline" size="sm" onClick={() => navigate('?section=carreras')}>
            Ir al listado de carreras
          </Button>
        }
      />
    );

  return (
    <>
    <div className="divide-y divide-neutral-bg">
      {published.map((p) => (
        <PublishedProgramRow
          key={p.id}
          program={p}
          onRetire={() => setToRetire(p)}
          isRetiring={retireProgram.isPending && retireProgram.variables?.id === p.id}
        />
      ))}
    </div>
    <ConfirmActionDialog
      open={toRetire !== null}
      onOpenChange={(o) => !o && setToRetire(null)}
      title="Retirar del catálogo"
      description={`${toRetire?.name} deja de aparecer en el catálogo de inscripciones. Los alumnos actuales no se ven afectados.`}
      confirmLabel="Retirar"
      pending={retireProgram.isPending}
      onConfirm={handleConfirmRetire}
    />
    </>
  );
}

function PublishedCourseRow({ course, onRetire, isRetiring }) {
  const cfg = COURSE_STATUS_CONFIG[course.status] ?? { label: course.status, tone: 'neutral' };
  return (
    <div className="flex w-full items-center justify-between gap-4 rounded-control px-4 py-3 transition-colors hover:bg-row-hover">
      <div className="min-w-0 flex-1">
        <span className="block truncate text-size-14 font-medium text-ink">{course.name}</span>
        <div className="flex items-center gap-2 mt-0.5">
          <StatusPill tone={cfg.tone}>{cfg.label}</StatusPill>
        </div>
      </div>
      <Button
        variant="outline"
        size="sm"
        onClick={() => onRetire(course.id)}
        loading={isRetiring}
        className="shrink-0 text-danger hover:border-danger/50 hover:text-danger"
      >
        <GlobeOff className="mr-1.5 h-3.5 w-3.5" />
        Retirar del catálogo
      </Button>
    </div>
  );
}

function PublishedCourseList({ navigate }) {
  const { data, isLoading, isError, refetch } = useCourses();
  const retireCourse = useSetCourseCatalogVisibility();

  const published = (data ?? []).filter((c) => c.visibleInCatalog);

  const [toRetire, setToRetire] = useState(null);

  async function handleConfirmRetire() {
    try {
      await retireCourse.mutateAsync({ id: toRetire.id, visible: false });
      toast.success('El curso fue retirado del catálogo');
      setToRetire(null);
    } catch {
      toast.error('No se pudo retirar el curso del catálogo.');
    }
  }

  if (isLoading) return <Skeleton rows={4} />;
  if (isError) return <LoadErrorState onRetry={refetch} resource="los cursos" bare />;
  if (!published.length)
    return (
      <EmptyState
        title="Sin cursos publicados"
        description="No hay cursos publicados en el catálogo."
        action={
          <Button variant="outline" size="sm" onClick={() => navigate('?section=cursos')}>
            Ir al listado de cursos
          </Button>
        }
      />
    );

  return (
    <>
    <div className="divide-y divide-neutral-bg">
      {published.map((c) => (
        <PublishedCourseRow
          key={c.id}
          course={c}
          onRetire={() => setToRetire(c)}
          isRetiring={retireCourse.isPending && retireCourse.variables?.id === c.id}
        />
      ))}
    </div>
    <ConfirmActionDialog
      open={toRetire !== null}
      onOpenChange={(o) => !o && setToRetire(null)}
      title="Retirar del catálogo"
      description={`${toRetire?.name} deja de aparecer en el catálogo de inscripciones. Los alumnos actuales no se ven afectados.`}
      confirmLabel="Retirar"
      pending={retireCourse.isPending}
      onConfirm={handleConfirmRetire}
    />
    </>
  );
}

function CourseList({ search, navigate }) {
  const { data, isLoading, isError, refetch } = useCourses();

  const filtered = (data ?? []).filter((c) => {
    if (!search) return true;
    return matchesSearch(c.name, search);
  });

  if (isLoading) return <Skeleton rows={4} />;
  if (isError) return <LoadErrorState onRetry={refetch} resource="los cursos" bare />;
  if (!filtered.length)
    return (
      <EmptyState
        title="Sin cursos"
        description={search ? 'Ningún curso coincide con la búsqueda.' : 'Todavía no hay cursos registrados.'}
        action={
          !search && (
            <Button variant="outline" size="sm" onClick={() => navigate('/administrativo/gestion-academica/cursos/nueva')}>
              <Plus className="mr-1.5 h-3.5 w-3.5" />
              Nuevo curso
            </Button>
          )
        }
      />
    );

  return (
    <div className="divide-y divide-neutral-bg">
      {filtered.map((c) => (
        <CourseRow key={c.id} course={c} navigate={navigate} />
      ))}
    </div>
  );
}

function ProgramList({ search, navigate }) {
  const { data, isLoading, isError, refetch } = usePrograms();

  const filtered = (data ?? []).filter((p) => {
    if (!search) return true;
    return matchesSearch(p.name, search);
  });

  if (isLoading) return <Skeleton rows={4} />;
  if (isError) return <LoadErrorState onRetry={refetch} resource="las carreras" bare />;
  if (!filtered.length)
    return (
      <EmptyState
        title="Sin carreras"
        description={search ? 'Ninguna carrera coincide con la búsqueda.' : 'Todavía no hay carreras registradas.'}
        action={
          !search && (
            <Button variant="outline" size="sm" onClick={() => navigate('/administrativo/gestion-academica/carreras/nueva')}>
              <Plus className="mr-1.5 h-3.5 w-3.5" />
              Nueva carrera
            </Button>
          )
        }
      />
    );

  return (
    <div className="divide-y divide-neutral-bg">
      {filtered.map((p) => (
        <ProgramRow key={p.id} program={p} navigate={navigate} />
      ))}
    </div>
  );
}

const PUBLISHED_OFFER_KINDS = [
  { id: 'carreras', label: 'Carreras publicadas' },
  { id: 'cursos', label: 'Cursos publicados' },
];

function OfertaAcademica({ navigate }) {
  const [ofertaTab, setOfertaTab] = useState('carreras');
  return (
    <div className="flex flex-col gap-4">
      <KpiSegmentedGroup label="Tipo de oferta publicada">
        {PUBLISHED_OFFER_KINDS.map((kind) => (
          <KpiFilterChip
            key={kind.id}
            variant="segmented"
            label={kind.label}
            pressed={ofertaTab === kind.id}
            onClick={() => setOfertaTab(kind.id)}
          />
        ))}
      </KpiSegmentedGroup>
      {ofertaTab === 'carreras' ? (
        <PublishedProgramList navigate={navigate} />
      ) : (
        <PublishedCourseList navigate={navigate} />
      )}
    </div>
  );
}

export function AdministrativoSubjects() {
  const navigate = useNavigate();
  const [searchParams, setSearchParams] = useSearchParams();
  const [search, setSearch] = useState('');

  const section = searchParams.get('section') ?? 'materias';
  const activeTab = searchParams.get('tab') ?? 'ACTIVE';
  const [lastSubjectTab, setLastSubjectTab] = useState(activeTab);
  const { permissionCodes } = useMyPermissions();
  const canAssignEvaluation = Boolean(permissionCodes?.has(ASSIGN_SUBJECT_EVALUATION_SCHEME_PERMISSION));
  const isReadOnlyEvaluation = Boolean(permissionCodes) && !canAssignEvaluation;
  const selectedSubjectIds = parseSelectedSubjectIds(searchParams.get('seleccion'));

  function handleSelectionChange(subjectIds) {
    setSearchParams(
      (current) => {
        const next = new URLSearchParams(current);
        if (subjectIds.length) next.set('seleccion', serializeSelectedSubjectIds(subjectIds));
        else next.delete('seleccion');
        return next;
      },
      { replace: true },
    );
  }

  function goToEvaluationAssignment() {
    navigate(`${ASSIGN_EVALUATION_PATH}?seleccion=${serializeSelectedSubjectIds(selectedSubjectIds)}`);
  }

  const evaluationSelection = canAssignEvaluation
    ? { selectedIds: selectedSubjectIds, onChange: handleSelectionChange, onAssign: goToEvaluationAssignment }
    : null;

  function handleSectionChange(s) {
    setSearchParams(s === 'materias' ? { section: s, tab: lastSubjectTab } : { section: s });
    setSearch('');
  }

  function handleTabChange(tab) {
    setLastSubjectTab(tab);
    setSearchParams({ section: 'materias', tab });
    setSearch('');
  }

  const searchPlaceholder = section === 'carreras' ? 'Buscar por nombre…' : 'Buscar por nombre o código…';

  return (
    <PageContainer
      title="Gestión académica"
      description="Materias, carreras, cursos y cohortes del instituto."
    >
      <AcademicManagementHome onViewAllPublishedPrograms={() => handleSectionChange('oferta')} />
      <div className="flex flex-col gap-4">
        <Tabs value={section} onValueChange={handleSectionChange}>
          <TabsList variant="line">
            <TabsTrigger value="materias">Banco de materias</TabsTrigger>
            <TabsTrigger value="carreras">Carreras</TabsTrigger>
            <TabsTrigger value="cursos">Cursos</TabsTrigger>
            <TabsTrigger value="oferta">Oferta académica</TabsTrigger>
          </TabsList>
        </Tabs>
        {section !== 'oferta' && (
          <Buscador value={search} onChange={setSearch} placeholder={searchPlaceholder} ariaLabel="Buscar" />
        )}
        {section === 'materias' ? (
          <SubjectBank
            activeTab={activeTab}
            search={search}
            onTabChange={handleTabChange}
            navigate={navigate}
            selection={evaluationSelection}
            isReadOnly={isReadOnlyEvaluation}
          />
        ) : (
          <Card className="p-4">
            {section === 'oferta' ? (
              <OfertaAcademica navigate={navigate} />
            ) : section === 'cursos' ? (
              <CourseList search={search} navigate={navigate} />
            ) : (
              <ProgramList search={search} navigate={navigate} />
            )}
          </Card>
        )}
      </div>
    </PageContainer>
  );
}
