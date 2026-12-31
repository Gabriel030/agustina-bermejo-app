import { useEffect, useRef, useState } from 'react';
import { useParams, useNavigate, useSearchParams, useLocation, Link } from 'react-router-dom';
import { ChevronLeft, Lock, Pencil as PencilLine, Plus, GitBranch, Globe, GlobeOff, Pencil, Power, PowerOff, Trash2, RotateCcw } from 'lucide-react';
import { toast } from '@/components/ui/toast-store';
import { PageContainer } from '@/components/PageContainer';
import { ProgramRequestsAndWaitlistCard } from '@/features/enrollment';
import { Card } from '@/components/Card';
import { StatusPill } from '@/components/StatusPill';
import { Skeleton } from '@/components/Skeleton';
import { Notice } from '@/components/Notice';
import { NativeSelect } from '@/components/ui/native-select';
import { LoadErrorState } from '@/components/LoadErrorState';
import { EmptyState } from '@/components/EmptyState';
import { Button } from '@/components/ui/button';
import { Tabs, TabsList, TabsTrigger, TabsContent } from '@/components/ui/tabs';
import {
  useProgram,
  useProgramSubjects,
  useActivateProgram,
  useSetProgramCatalogVisibility,
  useDeactivateProgramSubject,
  useActivateProgramSubject,
  useElectiveGroups,
  useProgramElectiveGroups,
} from '@/features/academic-structure/hooks/usePrograms';
import { useCurriculumPlanSubjects, useCurriculumPlans } from '@/features/academic-structure/hooks/useCurriculumPlans';
import { PlanVersionsTab } from '@/features/academic-structure/components/plan-versions/PlanVersionsTab';
import {
  canEditSubjects,
  defaultPlanOf,
  derivePlanStatus,
  isOpenToday,
  lockedLine,
  planOptionLabel,
} from '@/features/academic-structure/lib/curriculumPlans';
import { useScrollEdgeMask } from '@/hooks/useScrollEdgeMask';
import { todayIsoDate } from '@/lib/billing';
import { useMyModules } from '@/hooks/useMyModules';
import { PanelAgregarMateria } from './PanelAgregarMateria';
import { PanelCorrelativas } from './PanelCorrelativas';
import { useMyPermissions } from '@/hooks/useMyPermissions';
import { PlanCorrectionHistory } from '@/features/academic-structure/components/PlanCorrectionHistory';
import { ProgramSubjectSheet } from '@/features/academic-structure/components/ProgramSubjectSheet';
import { PlanDetailsSheet } from '@/features/academic-structure/components/PlanDetailsSheet';
import { ElectiveGroupSheet } from '@/features/academic-structure/components/ElectiveGroupSheet';
import { AniosLectivosSection } from '@/features/academic-structure/components/AniosLectivosSection';
import { ProgramAttendanceRegimeCard } from '@/features/academic-structure/components/ProgramAttendanceRegimeCard';
import { OfferingImageCard } from '@/features/academic-structure/components/OfferingImageCard';
import { CohortesSection } from '@/features/academic-structure/components/CohortesSection';
import ConfirmActionDialog from '@/components/ConfirmActionDialog';
import { ProgramDeactivateDialog } from '@/features/academic-structure/components/ProgramDeactivateDialog';
import { TEACHING_MODE_LABELS } from '@/lib/teachingMode';

const CATEGORY_LABELS = {
  MANDATORY: 'Obligatoria',
  ADDITIONAL_MANDATORY: 'Obligatoria adicional',
  ELECTIVE: 'Electiva',
};

const TERM_LABELS = {
  FIRST: '1.° cuatrimestre',
  SECOND: '2.° cuatrimestre',
  ANNUAL: 'Anual',
};

const LEVEL_LABELS = {
  UNDERGRADUATE: 'Pregrado',
  BACHELOR: 'De grado',
  GRADUATE: 'Posgrado',
  EXTENSION: 'Extensión',
  DIPLOMA: 'Diplomatura',
};

const STATUS_CONFIG = {
  ACTIVE: { label: 'Activa', tone: 'success' },
  INACTIVE: { label: 'Inactiva', tone: 'neutral' },
};

const PS_STATUS_CONFIG = {
  ACTIVE: { label: 'Activa', tone: 'success' },
  INACTIVE: { label: 'Inactiva', tone: 'neutral' },
};

function SubjectRow({ ps, usesCredits, onEdit, onCorrelativas, onRemove, onRestore, isRestoring, readOnly }) {
  const cfg = PS_STATUS_CONFIG[ps.status] ?? { label: ps.status, tone: 'neutral' };
  const meta = [
    ps.curricularTerm ? TERM_LABELS[ps.curricularTerm] : null,
    usesCredits && ps.credits != null ? `${ps.credits} créditos` : null,
    CATEGORY_LABELS[ps.category],
  ]
    .filter(Boolean)
    .join(' · ');

  return (
    <div className="flex w-full items-center justify-between gap-4 rounded-control px-4 py-3 transition-colors hover:bg-neutral-bg/60">
      <div className="min-w-0 flex-1">
        <div className="flex items-center gap-2">
          <span className="text-size-11 font-bold uppercase tracking-widest text-ink-faint">{ps.subjectCode}</span>
          {ps.status === 'INACTIVE' && <StatusPill tone={cfg.tone}>{cfg.label}</StatusPill>}
        </div>
        <span className="block truncate text-size-14 font-medium text-ink">{ps.subjectName}</span>
        {meta && <span className="text-size-12 text-ink-faint">{meta}</span>}
      </div>
      {onEdit && (
        <Button variant="ghost" size="xs" type="button" onClick={() => onEdit(ps)} className="text-ink-faint hover:text-ink" aria-label={`${readOnly ? 'Ver' : 'Editar'} ${ps.subjectName}`}>
          <Pencil className="h-3.5 w-3.5" />
          {readOnly ? 'Ver' : 'Editar'}
        </Button>
      )}
      {!readOnly && <div className="flex shrink-0 items-center gap-1">
        <Button
          variant="ghost"
          size="xs"
          type="button"
          onClick={() => onCorrelativas(ps)}
          className="text-ink-faint hover:text-ink"
          title="Correlativas">
          <GitBranch className="h-3.5 w-3.5" />
          Correlativas
        </Button>
        {ps.status === 'INACTIVE' ? (
          <Button
            variant="ghost"
            size="icon-sm"
            type="button"
            onClick={() => onRestore(ps)}
            disabled={isRestoring}
            aria-label={`Volver a agregar ${ps.subjectName} al plan`}
            title="Volver a agregar al plan"
            className="text-ink-faint">
            <RotateCcw className="h-3.5 w-3.5" />
          </Button>
        ) : (
          <Button
            variant="ghost-destructive"
            size="icon-sm"
            type="button"
            onClick={() => onRemove(ps)}
            aria-label={`Quitar ${ps.subjectName} del plan`}
            title="Quitar del plan">
            <Trash2 className="h-3.5 w-3.5" />
          </Button>
        )}
      </div>}
    </div>
  );
}

function readOnlyExpiredTitle(plan, today) {
  const status = derivePlanStatus(plan, today);
  return status.key === 'EXPIRING' ? `${status.label} · Solo lectura` : 'Versión vencida';
}

function yearBlockTitle(year, totalYears) {
  if (year === 0) return 'Sin año asignado';
  if (year > totalYears) return `${year}.° año (fuera de la duración de la carrera)`;
  return `${year}.° año`;
}

function YearBlock({ year, totalYears, subjects, usesCredits, onAgregar, onEdit, onCorrelativas, onRemove, onRestore, isRestoring, readOnly }) {
  const outOfRange = year > totalYears;
  return (
    <Card className="p-4" data-year-block={year}>
      <div className="mb-3 flex items-center justify-between">
        <h3 className={`text-size-11 font-bold uppercase tracking-widest ${outOfRange ? 'text-danger' : 'text-ink-faint'}`}>
          {yearBlockTitle(year, totalYears)}
        </h3>
        {!outOfRange && !readOnly && (
          <Button variant="outline" size="xs" onClick={() => onAgregar(year)}>
            <Plus className="mr-1 h-3 w-3" />
            Agregar materia
          </Button>
        )}
      </div>
      {outOfRange && (
        <p className="mb-2 text-size-12 text-ink-faint">
          Estas materias quedaron en un año mayor a la duración de la carrera. Quitalas del plan y volvé a agregarlas en el año correcto.
        </p>
      )}
      {subjects.length === 0 ? (
        <p className="py-2 text-size-13 text-ink-faint">Sin materias en este año.</p>
      ) : (
        <div className="divide-y divide-neutral-bg">
          {subjects.map((ps) => (
            <SubjectRow
              key={ps.id}
              ps={ps}
              usesCredits={usesCredits}
              onEdit={onEdit}
              onCorrelativas={onCorrelativas}
              onRemove={onRemove}
              onRestore={onRestore}
              isRestoring={isRestoring}
              readOnly={readOnly}
            />
          ))}
        </div>
      )}
    </Card>
  );
}

const DETAIL_TABS = ['plan', 'versiones', 'anios', 'cohortes'];

export function CarreraDetalle() {
  const { id } = useParams();
  const navigate = useNavigate();
  const [searchParams, setSearchParams] = useSearchParams();
  const requestedTab = searchParams.get('tab');
  const { billingEnabled } = useMyModules();
  const visibleTabs = billingEnabled ? DETAIL_TABS : DETAIL_TABS.filter((tab) => tab !== 'anios');
  const activeTab = visibleTabs.includes(requestedTab) ? requestedTab : 'plan';
  const {
    data: program,
    isLoading: loadingProgram,
    isError: programFailed,
    error: programError,
    refetch: refetchProgram,
  } = useProgram(id);
  const { data: plans, isLoading: loadingPlans } = useCurriculumPlans(id);
  const today = todayIsoDate();
  const planList = plans ?? [];
  const defaultPlan = defaultPlanOf(planList, today);
  const requestedVersion = Number(searchParams.get('version'));
  const shownPlan = planList.find((plan) => plan.id === requestedVersion) ?? defaultPlan;
  const {
    data: subjects,
    isLoading: loadingSubjects,
    isError: subjectsFailed,
    error: subjectsError,
    refetch: refetchSubjects,
  } = useProgramSubjects(loadingPlans || shownPlan ? null : id);
  const planSubjectsQuery = useCurriculumPlanSubjects(shownPlan?.id);
  const shownSubjects = shownPlan
    ? planSubjectsQuery
    : { data: subjects, isLoading: loadingSubjects, isError: subjectsFailed, error: subjectsError, refetch: refetchSubjects };
  const subjectsUnavailable = shownSubjects.isError && !shownSubjects.data;
  const noOpenPlan = planList.length > 0 && !planList.some((plan) => isOpenToday(plan, today));
  const planEditable = canEditSubjects(shownPlan);
  const { permissionCodes } = useMyPermissions();
  const canManagePrograms = permissionCodes?.has('academicstructure.manage_programs') ?? false;
  const canOpenSubject = planEditable || Boolean(shownPlan?.locked);
  const usesCredits = (shownPlan ?? program)?.usesCredits !== false;
  const tabsListRef = useRef(null);
  const { maskImage: tabsMask } = useScrollEdgeMask(tabsListRef);
  const shownPlanId = shownPlan?.id;

  useEffect(() => {
    if (activeTab !== 'plan' || !shownPlanId || requestedVersion === shownPlanId) return;
    setSearchParams(
      (previous) => {
        const next = new URLSearchParams(previous);
        next.set('version', String(shownPlanId));
        return next;
      },
      { replace: true },
    );
  }, [activeTab, shownPlanId, requestedVersion, setSearchParams]);
  const activateProgram = useActivateProgram();
  const setCatalogVisibility = useSetProgramCatalogVisibility();
  const deactivateProgramSubject = useDeactivateProgramSubject();
  const activateProgramSubject = useActivateProgramSubject();

  const [panelOpen, setPanelOpen] = useState(false);
  const [panelYear, setPanelYear] = useState(null);
  const [panelSession, setPanelSession] = useState(0);
  const [subjectToRemove, setSubjectToRemove] = useState(null);
  const [confirmAction, setConfirmAction] = useState(null);
  const [correlativasOpen, setCorrelativasOpen] = useState(false);
  const [correlativaPs, setCorrelativaPs] = useState(null);
  const [subjectToEdit, setSubjectToEdit] = useState(null);
  const [planDetailsOpen, setPlanDetailsOpen] = useState(false);
  const [groupToEdit, setGroupToEdit] = useState(null);
  const { pathname } = useLocation();
  const managementPath = `/${pathname.split('/')[1]}/gestion-academica`;
  const { data: electiveGroups } = useElectiveGroups();
  const { data: programElectiveGroups } = useProgramElectiveGroups(id);

  const versionsTabLink = '?tab=versiones';

  function handleSelectVersion(value) {
    const planId = Number(value);
    setSearchParams({ tab: 'plan', version: String(planId) }, { replace: true });
  }

  function handleViewPlanSubjects(planId) {
    setSearchParams({ tab: 'plan', version: String(planId) });
  }

  function handleAgregar(year) {
    setPanelYear(year === 0 ? null : year);
    setPanelSession((n) => n + 1);
    setPanelOpen(true);
  }

  async function handleConfirmRemove() {
    try {
      await deactivateProgramSubject.mutateAsync(subjectToRemove.id);
      toast.success(`${subjectToRemove.subjectName} se quitó del plan`);
      setSubjectToRemove(null);
    } catch {
      toast.error('No se pudo quitar la materia del plan.');
    }
  }

  async function handleRestore(ps) {
    try {
      await activateProgramSubject.mutateAsync(ps.id);
      toast.success(`${ps.subjectName} volvió al plan`);
    } catch {
      toast.error('No se pudo volver a agregar la materia al plan.');
    }
  }

  function handleCorrelativas(ps) {
    setCorrelativaPs(ps);
    setCorrelativasOpen(true);
  }

  async function handleToggleCatalog() {
    const visible = !program?.visibleInCatalog;
    try {
      await setCatalogVisibility.mutateAsync({ id, visible });
      toast.success(
        visible
          ? 'La carrera ahora aparece en el catálogo de inscripciones'
          : 'La carrera fue retirada del catálogo. Los alumnos actuales no se ven afectados.'
      );
      setConfirmAction(null);
    } catch {
      toast.error('No se pudo cambiar la visibilidad en el catálogo.');
    }
  }

  async function handleActivate() {
    try {
      await activateProgram.mutateAsync(id);
      toast.success('Carrera activada');
    } catch {
      toast.error('No se pudo cambiar el estado de la carrera.');
    }
  }

  if (!program && (loadingProgram || !programFailed)) {
    return (
      <PageContainer>
        <Skeleton className="h-8 w-64 rounded-card" />
      </PageContainer>
    );
  }

  if (!program) {
    return (
      <PageContainer>
        <LoadErrorState
          error={programError}
          onRetry={refetchProgram}
          resource="la carrera"
          backTo={`${managementPath}?section=carreras`}
          backLabel="carreras"
        />
      </PageContainer>
    );
  }

  const cfg = STATUS_CONFIG[program.status] ?? { label: program.status, tone: 'neutral' };
  const isActive = program.status === 'ACTIVE';

  const metaItems = [
    program.level ? LEVEL_LABELS[program.level] : null,
    program.teachingMode ? TEACHING_MODE_LABELS[program.teachingMode] : null,
    program.totalYears ? `${program.totalYears} ${program.totalYears === 1 ? 'año' : 'años'}` : null,
    program.usesCredits === false && 'Sin créditos',
    program.usesCredits !== false && program.totalCreditsRequired ? `${program.totalCreditsRequired} créditos` : null,
  ].filter(Boolean);

  const allSubjects = shownSubjects.data ?? [];
  const groupsById = new Map((electiveGroups ?? []).map((group) => [group.id, group]));
  const assignedGroups = (programElectiveGroups ?? []).map((assigned) => groupsById.get(assigned.electiveGroupId)).filter(Boolean);

  const subjectsByYear = allSubjects.reduce((acc, ps) => {
    const year = ps.curricularYear ?? 0;
    if (!acc[year]) acc[year] = [];
    acc[year].push(ps);
    return acc;
  }, {});

  const totalYears = program.totalYears ?? 1;
  const yearBlocks = [];
  for (let y = 1; y <= totalYears; y++) {
    yearBlocks.push(y);
  }
  Object.keys(subjectsByYear)
    .map(Number)
    .filter((y) => y > totalYears)
    .sort((a, b) => a - b)
    .forEach((y) => yearBlocks.push(y));
  if (subjectsByYear[0]) yearBlocks.push(0);

  return (
    <PageContainer>
      <div className="flex flex-col gap-4">
        <div>
          <Link
            to={`${managementPath}?section=carreras`}
            className="mb-1 flex items-center gap-1 text-size-12 text-ink-faint hover:text-ink"
          >
            <ChevronLeft className="h-3.5 w-3.5" />
            Carreras
          </Link>
          <div className="flex flex-wrap items-start justify-between gap-3">
            <div className="min-w-0">
              <div className="flex items-center gap-2">
                <h1 className="font-heading text-xl font-bold text-ink">{program.name}</h1>
                <StatusPill tone={cfg.tone}>{cfg.label}</StatusPill>
              </div>
              {metaItems.length > 0 && (
                <p className="mt-0.5 text-size-13 text-ink-faint">{metaItems.join(' · ')}</p>
              )}
            </div>
            <div className="flex shrink-0 items-center gap-2">
              <Button
                variant="outline"
                size="sm"
                onClick={() => navigate(`${managementPath}/carreras/${id}/editar`)}
              >
                <Pencil className="mr-1.5 h-3.5 w-3.5" />
                Editar
              </Button>
              <Button
                variant="outline"
                size="sm"
                onClick={() => (isActive ? setConfirmAction('deactivate') : handleActivate())}
                loading={activateProgram.isPending}
                className={isActive ? 'text-danger hover:border-danger/50 hover:text-danger' : ''}
              >
                {isActive ? (
                  <>
                    <PowerOff className="mr-1.5 h-3.5 w-3.5" />
                    Desactivar
                  </>
                ) : (
                  <>
                    <Power className="mr-1.5 h-3.5 w-3.5" />
                    Activar
                  </>
                )}
              </Button>
            </div>
          </div>
        </div>

        <Card className="p-4">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div className="flex items-center gap-2">
              <span className="text-size-12 font-medium uppercase tracking-widest text-ink-faint">Catálogo</span>
              <StatusPill tone={program.visibleInCatalog ? 'success' : 'neutral'}>
                {program.visibleInCatalog ? 'En catálogo' : 'No publicada'}
              </StatusPill>
            </div>
            <Button
              variant="outline"
              size="sm"
              onClick={() => (program.visibleInCatalog ? setConfirmAction('retire') : handleToggleCatalog())}
              loading={setCatalogVisibility.isPending}
              className={program.visibleInCatalog ? 'text-danger hover:border-danger/50 hover:text-danger' : ''}
            >
              {program.visibleInCatalog ? (
                <>
                  <GlobeOff className="mr-1.5 h-3.5 w-3.5" />
                  Retirar del catálogo
                </>
              ) : (
                <>
                  <Globe className="mr-1.5 h-3.5 w-3.5" />
                  Publicar en catálogo
                </>
              )}
            </Button>
          </div>
        </Card>

        <OfferingImageCard resource="programs" id={id} imageUrl={program.imageUrl} permission="academicstructure.manage_programs" />

        {program.awardedTitle && (
          <Card className="p-4">
            <h2 className="mb-1 text-size-11 font-bold uppercase tracking-widest text-ink-faint">
              Título que otorga
            </h2>
            <p className="break-words text-size-13-5 text-ink">{program.awardedTitle}</p>
          </Card>
        )}

        {program.graduationProfile && (
          <Card className="p-4">
            <h2 className="mb-1 text-size-11 font-bold uppercase tracking-widest text-ink-faint">
              Perfil del egresado
            </h2>
            <p className="text-size-13-5 text-ink">{program.graduationProfile}</p>
          </Card>
        )}

        <ProgramRequestsAndWaitlistCard programId={id} />

        <ProgramAttendanceRegimeCard programId={id} />

        <Tabs value={activeTab} onValueChange={(tab) => setSearchParams({ tab }, { replace: true })}>
          <TabsList
            ref={tabsListRef}
            variant="line"
            style={tabsMask ? { maskImage: tabsMask, WebkitMaskImage: tabsMask } : undefined}
          >
            <TabsTrigger value="plan">Plan de estudios</TabsTrigger>
            <TabsTrigger value="versiones">Versiones</TabsTrigger>
            {billingEnabled && <TabsTrigger value="anios">Años lectivos</TabsTrigger>}
            <TabsTrigger value="cohortes">Cohortes</TabsTrigger>
          </TabsList>

          <TabsContent value="plan">
            <div className="flex flex-col gap-4 pt-2">
              <div className="flex flex-col gap-2 md:flex-row md:items-center md:justify-between">
                <h2 className="text-size-11 font-bold uppercase tracking-widest text-ink-faint">Plan de estudios</h2>
                <div className="flex flex-wrap items-center gap-2 md:justify-end">
                  {planList.length > 0 && shownPlan && (
                    <div className="flex w-full items-center gap-2 md:w-auto">
                      <label htmlFor="plan-version-select" className="text-size-12 font-medium uppercase tracking-wide text-ink-faint">
                        Versión
                      </label>
                      <NativeSelect
                        id="plan-version-select"
                        className="min-w-0 flex-1 md:w-auto md:min-w-56 md:flex-none"
                        value={shownPlan?.id ?? ''}
                        onChange={(event) => handleSelectVersion(event.target.value)}
                      >
                        {[...planList]
                          .sort((a, b) => b.versionNumber - a.versionNumber)
                          .map((plan) => (
                            <option key={plan.id} value={plan.id}>
                              {planOptionLabel(plan, today)}
                            </option>
                          ))}
                      </NativeSelect>
                    </div>
                  )}
                  {shownPlan && canOpenSubject && (
                    <Button variant="outline" size="sm" onClick={() => setPlanDetailsOpen(true)}>
                      <Pencil className="mr-1.5 h-3.5 w-3.5" />
                      Datos del plan
                    </Button>
                  )}
                  {!subjectsUnavailable && planEditable && (
                    <Button variant="primary" size="sm" onClick={() => handleAgregar(1)}>
                      <Plus className="mr-1.5 h-3.5 w-3.5" />
                      Agregar materia
                    </Button>
                  )}
                </div>
              </div>

              {shownPlan && !planEditable && (
                <Notice tone="neutral" className="flex items-start gap-2">
                  <Lock className="mt-0.5 size-4 shrink-0" aria-hidden="true" />
                  <span>
                    <b>
                      {shownPlan.status === 'EXPIRED' ? readOnlyExpiredTitle(shownPlan, today) : 'Solo lectura'}
                      {shownPlan.locked ? ` · ${lockedLine(shownPlan)}` : ''}
                    </b>
                    <br />
                    {noOpenPlan ? 'No hay una versión vigente. ' : ''}No se pueden cambiar sus materias. Para modificar el plan, creá una versión nueva desde{' '}
                    <Link to={versionsTabLink} className="font-bold text-primary underline">
                      Versiones
                    </Link>
                    .
                  </span>
                </Notice>
              )}
              {shownPlan && shownPlan.status === 'DRAFT' && (
                <Notice tone="accent" className="flex items-start gap-2">
                  <PencilLine className="mt-0.5 size-4 shrink-0" aria-hidden="true" />
                  <span>
                    <b>Borrador</b> · se puede editar. Activalo desde{' '}
                    <Link to={versionsTabLink} className="font-bold text-primary underline">
                      Versiones
                    </Link>{' '}
                    cuando esté listo.
                  </span>
                </Notice>
              )}

              {loadingPlans || shownSubjects.isLoading ? (
                <Skeleton className="h-24 w-full" />
              ) : subjectsUnavailable ? (
                <LoadErrorState error={shownSubjects.error} onRetry={shownSubjects.refetch} resource="el plan de estudios" />
              ) : (
                <div className="flex flex-col gap-3">
                  {yearBlocks.map((y) => (
                    <YearBlock
                      key={y}
                      year={y}
                      totalYears={totalYears}
                      subjects={subjectsByYear[y] ?? []}
                      usesCredits={usesCredits}
                      onAgregar={handleAgregar}
                      onEdit={canOpenSubject ? setSubjectToEdit : null}
                      onCorrelativas={handleCorrelativas}
                      onRemove={setSubjectToRemove}
                      onRestore={handleRestore}
                      isRestoring={activateProgramSubject.isPending}
                      readOnly={!planEditable}
                    />
                  ))}
                  {assignedGroups.length > 0 && (
                    <Card className="p-4" aria-label="Grupos electivos">
                      <h3 className="mb-3 text-size-11 font-bold uppercase tracking-widest text-ink-faint">Grupos electivos</h3>
                      <div className="divide-y divide-neutral-bg">
                        {assignedGroups.map((group) => (
                          <div key={group.id} className="flex items-center justify-between gap-3 py-2">
                            <span className="text-size-14 font-medium text-ink">{group.name}</span>
                            <Button variant="ghost" size="xs" onClick={() => setGroupToEdit(group)} aria-label={`Editar el grupo ${group.name}`}>
                              <Pencil className="h-3.5 w-3.5" />
                              Editar
                            </Button>
                          </div>
                        ))}
                      </div>
                    </Card>
                  )}
                  {shownPlan?.locked && canManagePrograms && <PlanCorrectionHistory planId={shownPlan.id} />}
                  {yearBlocks.length === 0 && (
                    <Card className="p-6">
                      <EmptyState
                        title="Plan de estudios vacío"
                        description="Agregá materias para construir el plan."
                      />
                    </Card>
                  )}
                </div>
              )}
            </div>
          </TabsContent>

          <TabsContent value="versiones">
            <PlanVersionsTab programId={id} onViewSubjects={handleViewPlanSubjects} />
          </TabsContent>

          {billingEnabled && (
            <TabsContent value="anios">
              <div className="mt-4">
                <AniosLectivosSection programId={id} />
              </div>
            </TabsContent>
          )}

          <TabsContent value="cohortes">
            <div className="pt-2">
              <CohortesSection programId={id} />
            </div>
          </TabsContent>
        </Tabs>
      </div>

      <PanelAgregarMateria
        key={panelSession}
        open={panelOpen}
        onClose={() => setPanelOpen(false)}
        programId={id}
        planId={shownPlan?.id ?? null}
        defaultYear={panelYear}
        totalYears={program.totalYears}
        usesCredits={usesCredits}
      />

      {subjectToEdit && (
        <ProgramSubjectSheet
          key={subjectToEdit.id}
          open
          onClose={() => setSubjectToEdit(null)}
          programSubject={subjectToEdit}
          programId={id}
          plan={shownPlan}
          totalYears={program.totalYears}
          usesCredits={usesCredits}
        />
      )}

      {planDetailsOpen && shownPlan && (
        <PlanDetailsSheet key={shownPlan.id} open onClose={() => setPlanDetailsOpen(false)} plan={shownPlan} programId={id} />
      )}

      {groupToEdit && <ElectiveGroupSheet key={groupToEdit.id} open onClose={() => setGroupToEdit(null)} group={groupToEdit} />}

      <PanelCorrelativas
        open={correlativasOpen}
        onClose={() => setCorrelativasOpen(false)}
        programId={id}
        planId={shownPlan?.id ?? null}
        plan={shownPlan}
        programSubjectId={correlativaPs?.id}
        subjectName={correlativaPs?.subjectName}
        planLabel={shownPlan ? `versión ${shownPlan.versionNumber}` : undefined}
      />

      <ConfirmActionDialog
        open={subjectToRemove !== null}
        onOpenChange={(o) => !o && setSubjectToRemove(null)}
        title="Quitar materia del plan"
        description={`${subjectToRemove?.subjectName} va a quedar inactiva en el plan de estudios. Podés volver a agregarla más adelante.`}
        confirmLabel="Quitar del plan"
        pending={deactivateProgramSubject.isPending}
        onConfirm={handleConfirmRemove}
      />

      <ProgramDeactivateDialog
        open={confirmAction === 'deactivate'}
        programId={id}
        onOpenChange={(o) => !o && setConfirmAction(null)}
        onDeactivated={() => toast.success('Carrera desactivada')}
      />

      <ConfirmActionDialog
        open={confirmAction === 'retire'}
        onOpenChange={(o) => !o && setConfirmAction(null)}
        title="Retirar del catálogo"
        description="La carrera deja de aparecer en el catálogo de inscripciones. Los alumnos actuales no se ven afectados."
        confirmLabel="Retirar"
        pending={setCatalogVisibility.isPending}
        onConfirm={handleToggleCatalog}
      />
    </PageContainer>
  );
}
