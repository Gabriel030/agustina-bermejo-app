import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { AlertTriangle, BookOpen, CalendarDays, ChevronRight, GraduationCap, Layers, Plus } from 'lucide-react';
import { Card } from '@/components/Card';
import { StatCard } from '@/components/StatCard';
import { Notice } from '@/components/Notice';
import { Skeleton } from '@/components/Skeleton';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Button } from '@/components/ui/button';
import { useAcademicManagementSummary } from '@/features/academic-structure/hooks/useAcademicManagementSummary';
import { useMyModules } from '@/hooks/useMyModules';
import { NuevaCohortDialog } from './NuevaCohortDialog';
import { CohortProgramPickerDialog } from './CohortProgramPickerDialog';

const BASE_PATH = '/administrativo/gestion-academica';
const MAX_VISIBLE_ALERTS = 3;

function SectionHeading({ id, className = '', children }) {
  return (
    <h2 id={id} className={`font-heading text-size-15 font-semibold text-ink ${className}`}>
      {children}
    </h2>
  );
}

function KpiValue({ value, hint, highlighted = false }) {
  return (
    <div className="flex flex-col gap-1">
      <span className={`font-heading text-size-26 font-bold ${highlighted ? 'text-primary' : 'text-ink'}`}>{value}</span>
      <span className="text-size-12 text-ink-faint">{hint}</span>
    </div>
  );
}

function KpiGrid({ summary }) {
  const noPrograms = summary.activeProgramsCount === 0;
  const hasOpenCohorts = summary.openCohortsCount > 0;
  return (
    <div className="grid grid-cols-2 gap-3 md:grid-cols-4">
      <StatCard label="Carreras activas" to={`${BASE_PATH}?section=carreras`} className="p-3 md:p-5">
        <div className="flex items-start justify-between gap-2">
          <KpiValue
            value={summary.activeProgramsCount}
            hint={noPrograms ? 'Todavía no cargaste carreras' : `${summary.publishedProgramsCount} publicadas en el catálogo`}
          />
          <BookOpen className="size-4 shrink-0 text-ink-faint" aria-hidden="true" />
        </div>
      </StatCard>
      <StatCard label="Cursos activos" to={`${BASE_PATH}?section=cursos`} className="p-3 md:p-5">
        <div className="flex items-start justify-between gap-2">
          <KpiValue
            value={summary.activeCoursesCount}
            hint={summary.activeCoursesCount === 0 ? 'Todavía no cargaste cursos' : 'En el catálogo'}
          />
          <GraduationCap className="size-4 shrink-0 text-ink-faint" aria-hidden="true" />
        </div>
      </StatCard>
      <StatCard label="Materias en el banco" to={`${BASE_PATH}?section=materias&tab=ACTIVE`} className="p-3 md:p-5">
        <div className="flex items-start justify-between gap-2">
          <KpiValue
            value={summary.subjectsCount}
            hint={summary.subjectsCount === 0 ? 'El banco está vacío' : 'Materias activas'}
          />
          <Layers className="size-4 shrink-0 text-ink-faint" aria-hidden="true" />
        </div>
      </StatCard>
      <StatCard label="Cohortes abiertas" className="p-3 md:p-5">
        <div className="flex items-start justify-between gap-2">
          <KpiValue
            value={summary.openCohortsCount}
            highlighted={hasOpenCohorts}
            hint={hasOpenCohorts ? 'Con admisión vigente' : 'Sin cohortes'}
          />
          <CalendarDays className="size-4 shrink-0 text-ink-faint" aria-hidden="true" />
        </div>
      </StatCard>
    </div>
  );
}

function KpiGridSkeleton() {
  return (
    <div className="grid grid-cols-2 gap-3 md:grid-cols-4" aria-busy="true" data-testid="management-home-skeleton">
      {[0, 1, 2, 3].map((index) => (
        <Card key={index} className="flex flex-col gap-3 p-3 md:p-5">
          <Skeleton className="h-3 w-3/5" />
          <Skeleton className="h-7 w-2/5" />
        </Card>
      ))}
    </div>
  );
}

function PanelSkeleton() {
  return (
    <Card className="flex flex-col gap-3 p-4" aria-busy="true">
      <Skeleton className="h-4 w-1/3" />
      <Skeleton className="h-4 w-full" />
      <Skeleton className="h-4 w-full" />
      <Skeleton className="h-4 w-4/5" />
    </Card>
  );
}

function PublishedWithoutCohortsAlerts({ programs, onAddCohort }) {
  if (programs.length === 0) return null;
  const visible = programs.slice(0, MAX_VISIBLE_ALERTS);
  const hidden = programs.length - visible.length;
  return (
    <div className="flex flex-col gap-2">
      {visible.map((program) => (
        <Notice
          key={program.id}
          tone="warning"
          role="status"
          className="flex flex-wrap items-center gap-x-3 gap-y-2 rounded-card px-4 py-3 text-size-13"
        >
          <AlertTriangle className="size-4 shrink-0" aria-hidden="true" />
          <span className="min-w-48 flex-1">
            <b className="font-bold">{program.name}</b> está publicada pero no tiene cohortes de ingreso abiertas.
          </span>
          {onAddCohort && (
            <Button variant="outline" size="sm" className="min-h-11 md:min-h-0" onClick={() => onAddCohort(program.id)}>
              <Plus className="mr-1 h-3.5 w-3.5" />
              Agregar cohorte
            </Button>
          )}
        </Notice>
      ))}
      {hidden > 0 && (
        <p className="px-1 text-size-12 text-ink-faint">
          {hidden === 1 ? 'Hay 1 carrera publicada más' : `Hay ${hidden} carreras publicadas más`} sin cohortes abiertas.
        </p>
      )}
    </div>
  );
}

function RecentPublishedPrograms({ programs, onViewAll }) {
  if (programs.length === 0) {
    return <p className="py-3 text-size-13 text-ink-faint">Todavía no hay carreras publicadas.</p>;
  }
  return (
    <>
      <ul className="flex flex-col">
        {programs.map((program) => (
          <li key={program.id} className="border-t border-border first:border-t-0">
            <Link
              to={`${BASE_PATH}/carreras/${program.id}`}
              className="flex min-h-11 items-center justify-between gap-2 text-size-14 font-semibold text-ink hover:text-primary"
            >
              <span className="min-w-0 truncate">{program.name}</span>
              <ChevronRight className="h-4 w-4 shrink-0 text-ink-faint" aria-hidden="true" />
            </Link>
          </li>
        ))}
      </ul>
      <div>
        <Button variant="text" className="min-h-11 md:min-h-0" onClick={onViewAll}>
          Ver todas las carreras publicadas
          <ChevronRight className="ml-1 h-4 w-4" aria-hidden="true" />
        </Button>
      </div>
    </>
  );
}

function QuickActionsPanel({ summary, onNewCohort, onViewAllPublished }) {
  const navigate = useNavigate();
  return (
    <Card className="flex min-w-0 flex-col gap-3 p-4" aria-labelledby="management-home-actions" role="region">
      <SectionHeading id="management-home-actions">Acciones frecuentes</SectionHeading>
      <div className="grid grid-cols-2 gap-2 md:grid-cols-4">
        <Button variant="primary" className="min-h-11 justify-start md:min-h-8" onClick={() => navigate(`${BASE_PATH}/nueva`)}>
          <Plus className="mr-1.5 h-3.5 w-3.5" />
          Nueva materia
        </Button>
        <Button variant="outline" className="min-h-11 justify-start md:min-h-8" onClick={() => navigate(`${BASE_PATH}/carreras/nueva`)}>
          <Plus className="mr-1.5 h-3.5 w-3.5" />
          Nueva carrera
        </Button>
        <Button variant="outline" className="min-h-11 justify-start md:min-h-8" onClick={() => navigate(`${BASE_PATH}/cursos/nueva`)}>
          <Plus className="mr-1.5 h-3.5 w-3.5" />
          Nuevo curso
        </Button>
        {onNewCohort && (
          <Button
            variant="outline"
            className="min-h-11 justify-start md:min-h-8"
            disabled={summary.activePrograms.length === 0}
            onClick={onNewCohort}
          >
            <Plus className="mr-1.5 h-3.5 w-3.5" />
            Nueva cohorte
          </Button>
        )}
      </div>
      <SectionHeading id="management-home-recent" className="mt-2">Carreras publicadas recientemente</SectionHeading>
      <RecentPublishedPrograms programs={summary.recentPublishedPrograms} onViewAll={onViewAllPublished} />
    </Card>
  );
}

export function AcademicManagementHome({ onViewAllPublishedPrograms }) {
  const { summary, isLoading, isError, refetch } = useAcademicManagementSummary();
  const [pickerOpen, setPickerOpen] = useState(false);
  const [cohortProgramId, setCohortProgramId] = useState(null);
  const { billingMode } = useMyModules();
  const canCreateCohort = billingMode === 'FULL';

  if (isLoading) {
    return (
      <div className="flex flex-col gap-4">
        <KpiGridSkeleton />
        <PanelSkeleton />
      </div>
    );
  }

  if (isError) {
    return (
      <Card className="p-4">
        <LoadErrorState onRetry={refetch} resource="el resumen" bare />
      </Card>
    );
  }

  return (
    <div className="flex flex-col gap-4">
      <KpiGrid summary={summary} />
      <PublishedWithoutCohortsAlerts programs={summary.publishedWithoutOpenCohorts} onAddCohort={canCreateCohort ? setCohortProgramId : undefined} />
      <QuickActionsPanel
        summary={summary}
        onNewCohort={canCreateCohort ? () => setPickerOpen(true) : undefined}
        onViewAllPublished={onViewAllPublishedPrograms}
      />
      <CohortProgramPickerDialog
        open={pickerOpen}
        programs={summary.activePrograms}
        onClose={() => setPickerOpen(false)}
        onPick={(programId) => {
          setPickerOpen(false);
          setCohortProgramId(programId);
        }}
      />
      {canCreateCohort && (
        <NuevaCohortDialog
          open={cohortProgramId !== null}
          onClose={() => setCohortProgramId(null)}
          programId={cohortProgramId}
        />
      )}
    </div>
  );
}
