import { useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { CheckCircle2, GraduationCap, Plus, Star, TrendingUp } from 'lucide-react';
import { Card } from '@/components/Card';
import { PageContainer } from '@/components/PageContainer';
import { StatCard } from '@/components/StatCard';
import { Stagger } from '@/components/Stagger';
import { ProgressBar } from '@/components/ProgressBar';
import { CohortCode } from '@/components/CohortCode';
import { StatusPill } from '@/components/StatusPill';
import { EmptyState } from '@/components/EmptyState';
import { Skeleton } from '@/components/Skeleton';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Button } from '@/components/ui/button';
import { OfflineAwareButton } from '@/components/offline/OfflineAwareButton';
import { Select, SelectTrigger, SelectContent, SelectItem, SelectValue } from '@/components/ui/select';
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs';
import { StudentRegularityNotice } from '@/features/workspace/components/StudentRegularityNotice';
import { useNotRegularNotice } from '@/features/workspace/hooks/useNotRegularNotice';
import { TabTramites } from '@/features/workspace/components/TabTramites';
import { TabMaterias } from '@/features/workspace/components/TabMaterias';
import { TabPlanDeEstudio } from '@/features/workspace/components/TabPlanDeEstudio';
import { TabNotas } from '@/features/evaluation';
import { TabAsistencia } from '@/features/attendance';
import { TabMesasDeExamen } from '@/features/evaluation';
import { GraduationRequestAction } from '@/features/graduation';
import { describeRegularity, useMyRegularity } from '@/features/identity';
import { InscripcionMaterias, useMisInscripciones, useMisMatriculaciones, useMiProgreso, useCurriculumProgress } from '@/features/enrollment';

function StatLabel({ icon: Icon, children }) {
  return (
    <span className="flex items-center gap-1.5">
      <Icon className="h-3.5 w-3.5" aria-hidden="true" />
      {children}
    </span>
  );
}

export function AlumnoMisCarreras() {
  const [searchParams, setSearchParams] = useSearchParams();
  const {
    data: matriculaciones,
    isLoading: cargandoMatriculaciones,
    isError: matriculacionesFallaron,
    error: errorMatriculaciones,
    refetch: recargarMatriculaciones,
  } = useMisMatriculaciones();

  const activas = (matriculaciones ?? [])
    .filter((m) => m.status !== 'WITHDRAWN')
    .sort((a, b) => Number(a.status === 'COMPLETED') - Number(b.status === 'COMPLETED'));
  const carreraParam = searchParams.get('carrera');
  const matricula = activas.find((m) => m.id === Number(carreraParam)) ?? activas[0];
  const graduated = matricula?.status === 'COMPLETED';
  const requestedTab = searchParams.get('tab') ?? 'materias';
  const tab = requestedTab === 'egreso' ? 'tramites' : requestedTab;
  const showsPlanMap = tab === 'plan-de-estudio' && searchParams.get('vista') === 'mapa';

  const { data: progreso } = useMiProgreso(matricula?.id);
  const { data: regularity } = useMyRegularity('PROGRAM', graduated ? null : matricula?.id);
  const regularityView = regularity ? describeRegularity(regularity) : null;
  const { data: sectionEnrollments } = useMisInscripciones();
  const programSectionEnrollments = (sectionEnrollments ?? []).filter((enrollment) => enrollment.programEnrollmentId === matricula?.id);
  const baseNotice = useNotRegularNotice(graduated ? null : regularity, programSectionEnrollments);
  const notRegularNotice = baseNotice && {
    ...baseNotice,
    attendanceTo: baseNotice.attendanceTo && `/alumno/mis-carreras?tab=asistencia&carrera=${matricula.id}`,
  };
  const [enrolling, setEnrolling] = useState(false);
  const { data: curriculum } = useCurriculumProgress(matricula?.id);
  const summary = curriculum?.summary;
  const aprobadasCount = summary?.counts.approved;
  const totalMateriasPlan = curriculum?.subjects.length;
  const porcentajeAvance =
    summary?.completionPercent ?? (summary?.mandatoryTotal ? (summary.mandatoryApproved / summary.mandatoryTotal) * 100 : 0);

  function cambiarCarrera(value) {
    searchParams.set('carrera', value);
    setEnrolling(false);
    searchParams.delete('estado');
    searchParams.delete('materia');
    setSearchParams(searchParams, { replace: true });
  }

  function cambiarTab(nuevoTab) {
    searchParams.set('tab', nuevoTab);
    searchParams.delete('tramite');
    searchParams.delete('estado');
    searchParams.delete('materia');
    setSearchParams(searchParams, { replace: true });
  }

  if (cargandoMatriculaciones) {
    return (
      <PageContainer>
        <div className="flex items-center justify-between gap-4">
          <Skeleton className="h-8 w-48" />
          <Skeleton className="h-11 w-56" />
        </div>
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
          <Skeleton className="h-24" />
          <Skeleton className="h-24" />
          <Skeleton className="h-24" />
        </div>
        <Skeleton className="h-11 w-3/4" />
        <Skeleton className="h-72" />
      </PageContainer>
    );
  }

  if (matriculacionesFallaron) {
    return (
      <PageContainer>
        <LoadErrorState error={errorMatriculaciones} onRetry={recargarMatriculaciones} resource="tus carreras" distinguishForbidden backTo="/alumno/inicio" backLabel="Inicio" />
      </PageContainer>
    );
  }

  if (activas.length === 0) {
    return (
      <PageContainer title="Mis carreras">
        <Card className="flex flex-1 flex-col p-12">
          <EmptyState
            icon={GraduationCap}
            title="Todavía no estás matriculado en ninguna carrera"
            description="Elegí una carrera en el Catálogo para solicitar tu alta."
            action={
              <Button asChild variant="primary" className="h-11 px-4">
                <Link to="/catalogo?tab=carreras">Ir al Catálogo</Link>
              </Button>
            }
          />
        </Card>
      </PageContainer>
    );
  }

  const studyPlanPath = `/alumno/mis-carreras?tab=plan-de-estudio&carrera=${matricula.id}`;

  return (
    <PageContainer
      title="Mis carreras"
      description="Tu avance, tus notas y tus trámites en cada carrera."
      action={
        <div className="flex w-full flex-col gap-2 sm:w-auto sm:flex-row sm:items-center">
          {tab === 'tramites' && <GraduationRequestAction key={matricula.id} carreraId={matricula.id} />}
          {!graduated && !enrolling && (
            <OfflineAwareButton variant="primary" className="h-11" onClick={() => setEnrolling(true)}>
              <Plus aria-hidden="true" />
              Inscribirme a materias
            </OfflineAwareButton>
          )}
        </div>
      }
    >
      <Card className="flex flex-col gap-4 border-primary/30 p-5 sm:flex-row sm:items-center sm:justify-between">
        <div className="flex min-w-0 flex-col gap-2">
          <span className="text-size-12 font-semibold tracking-wide text-ink-faint uppercase">Carrera</span>
          <h2 className="font-heading text-size-17 font-bold text-pretty text-ink">{matricula.programName}</h2>
          <span className="flex flex-wrap items-center gap-x-2 gap-y-1.5">
            {graduated && (
              <StatusPill tone="success" icon={CheckCircle2}>
                Carrera finalizada
              </StatusPill>
            )}
            {progreso && !graduated && (
              <StatusPill tone={progreso.hasActiveCoursework ? 'success' : 'neutral'}>
                {progreso.hasActiveCoursework ? 'Con cursada activa' : 'Sin cursada activa'}
              </StatusPill>
            )}
            {regularityView && regularityView.tone !== 'neutral' && <StatusPill tone={regularityView.tone}>{regularityView.label}</StatusPill>}
            {regularityView && regularityView.tone !== 'neutral' && regularityView.details.length > 0 && (
              <span className="text-size-12 text-ink-faint">{regularityView.details.join(' · ')}</span>
            )}
          </span>
          <span className="flex flex-wrap items-center gap-2 text-size-13 text-ink-soft">
            <span>Mi cohorte</span>
            {matricula.cohortCode ? (
              <CohortCode code={matricula.cohortCode} />
            ) : (
              <span className="text-ink-faint">Todavía no tenés cohorte asignada</span>
            )}
          </span>
        </div>
        <div className="flex w-full flex-col gap-1.5 sm:w-72">
          <span className="text-size-12 font-semibold text-ink-soft">Cambiar de carrera</span>
          <Select value={String(matricula?.id ?? '')} onValueChange={cambiarCarrera}>
            <SelectTrigger aria-label="Carrera" className="w-full data-[size=default]:h-11">
              <SelectValue />
            </SelectTrigger>
            <SelectContent>
              {activas.map((m) => (
                <SelectItem key={m.id} value={String(m.id)}>
                  {m.status === 'COMPLETED' ? `${m.programName} (finalizada)` : m.programName}
                </SelectItem>
              ))}
            </SelectContent>
          </Select>
        </div>
      </Card>
      <StudentRegularityNotice notice={notRegularNotice} details={regularityView?.details} />
      <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
        <Stagger>
          <StatCard label={<StatLabel icon={CheckCircle2}>Materias aprobadas</StatLabel>} to={studyPlanPath}>
            <div className="font-heading text-size-22 font-bold text-ink">
              {aprobadasCount ?? '—'}
              {totalMateriasPlan != null && <span className="text-size-16 font-semibold text-ink-faint"> / {totalMateriasPlan}</span>}
            </div>
          </StatCard>
          {summary?.usesCredits !== false && (
            <StatCard label={<StatLabel icon={Star}>Créditos acumulados</StatLabel>} to={studyPlanPath}>
              <div className="font-heading text-size-22 font-bold text-ink">
                {summary ? summary.accumulatedCredits : '—'}
                {summary && (
                  <span className="text-size-16 font-semibold text-ink-faint"> / {summary.requiredCredits}</span>
                )}
              </div>
            </StatCard>
          )}
          {!showsPlanMap && (
            <StatCard label={<StatLabel icon={TrendingUp}>Avance del plan</StatLabel>} to={studyPlanPath}>
              <ProgressBar value={porcentajeAvance} label="Avance del plan" className="mt-1.5" />
            </StatCard>
          )}
        </Stagger>
      </div>

      {enrolling ? (
        <InscripcionMaterias carreraId={matricula.id} onCerrar={() => setEnrolling(false)} />
      ) : (
      <Tabs value={tab} onValueChange={cambiarTab}>
        <TabsList variant="line">
          <TabsTrigger value="materias">Materias</TabsTrigger>
          <TabsTrigger value="notas">Notas</TabsTrigger>
          <TabsTrigger value="mesas-de-examen">Mesas de examen</TabsTrigger>
          <TabsTrigger value="asistencia">Asistencia</TabsTrigger>
          <TabsTrigger value="plan-de-estudio">Plan de estudio</TabsTrigger>
          <TabsTrigger value="tramites">Trámites</TabsTrigger>
        </TabsList>
        <TabsContent value={tab} className="mt-4 flex flex-1 flex-col">
          {tab === 'materias' && <TabMaterias key={matricula.id} carreraId={matricula.id} />}
          {tab === 'plan-de-estudio' && <TabPlanDeEstudio key={matricula.id} carreraId={matricula.id} />}
          {tab === 'notas' && <TabNotas key={matricula.id} carreraId={matricula.id} />}
          {tab === 'asistencia' && <TabAsistencia key={matricula.id} carreraId={matricula.id} />}
          {tab === 'mesas-de-examen' && <TabMesasDeExamen key={matricula.id} carreraId={matricula.id} />}
          {tab === 'tramites' && <TabTramites key={matricula.id} carreraId={matricula.id} onSeeStudyPlan={() => cambiarTab('plan-de-estudio')} />}
        </TabsContent>
      </Tabs>
      )}
    </PageContainer>
  );
}
