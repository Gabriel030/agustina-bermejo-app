import { Link, useSearchParams } from 'react-router-dom';
import { BookOpen, CalendarDays, ChevronRight, Plus } from 'lucide-react';
import { EmptyState } from '@/components/EmptyState';
import { Card } from '@/components/Card';
import { LoadErrorState } from '@/components/LoadErrorState';
import { PageContainer } from '@/components/PageContainer';
import { ProgressBar } from '@/components/ProgressBar';
import { Skeleton } from '@/components/Skeleton';
import { StatusPill } from '@/components/StatusPill';
import { KpiFilterChip } from '@/components/KpiFilterChip';
import { KpiSegmentedGroup } from '@/components/KpiSegmentedGroup';
import { formatDate } from '@/lib/billing';
import { formatSeatHoldDeadline, isCourseSeatHeld } from '@/lib/courseSeatHold';
import { Button } from '@/components/ui/button';
import { useMisCursos } from '@/features/enrollment/hooks/useStudentEnrollment';
import {
  describeCourseEnrollmentStatus,
  isCourseEnrollmentInProgress,
} from '@/features/enrollment/lib/courseEnrollmentStatus';

const TABS = ['en-curso', 'terminados'];
const CATALOG_COURSES_PATH = '/catalogo?tab=cursos';

function formatEnrollmentDate(value) {
  return value ? new Date(value).toLocaleDateString('es-AR') : null;
}

function describeCourseDates({ startDate, endDate }) {
  if (startDate && endDate) return `Cursada del ${formatDate(startDate)} al ${formatDate(endDate)}`;
  if (startDate) return `Cursada desde el ${formatDate(startDate)}`;
  return endDate ? `Cursada hasta el ${formatDate(endDate)}` : null;
}

function CourseCard({ enrollment }) {
  const { label, tone } = describeCourseEnrollmentStatus(enrollment.status);
  const enrolledOn = formatEnrollmentDate(enrollment.enrollmentDate);
  const courseDates = describeCourseDates(enrollment);

  return (
    <Link
      to={`/alumno/mis-cursos/${enrollment.id}`}
      className="block rounded-card focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-(--focus-ring)"
    >
    <Card interactive className="flex h-full flex-col gap-4 p-5">
      <div className="flex items-center justify-between gap-3">
        <div className="flex size-10 items-center justify-center rounded-card bg-accent-soft text-primary">
          <CalendarDays className="size-5" aria-hidden="true" />
        </div>
        <StatusPill tone={tone}>{label}</StatusPill>
      </div>
      <div>
        <div className="font-heading text-size-15 font-semibold text-ink">{enrollment.courseName}</div>
        {courseDates && <div className="mt-0.5 text-size-12 text-ink-faint">{courseDates}</div>}
        {isCourseSeatHeld(enrollment) && (
          <div className="mt-0.5 text-size-12 font-semibold text-ink">
            Pagá antes del {formatSeatHoldDeadline(enrollment.paymentDueAt)}
          </div>
        )}
        {enrolledOn && <div className="mt-0.5 text-size-12 text-ink-faint">Inscripto el {enrolledOn}</div>}
      </div>
      {enrollment.progressPercent != null && <ProgressBar label="Progreso" value={enrollment.progressPercent} />}
      <span className="flex items-center justify-end gap-1 text-size-13 font-semibold text-primary">
        Ver detalle <ChevronRight className="size-4" aria-hidden="true" />
      </span>
    </Card>
    </Link>
  );
}

function CatalogCard() {
  return (
    <Link
      to={CATALOG_COURSES_PATH}
      className="flex min-h-40 flex-col items-center justify-center gap-2.5 rounded-card border border-dashed border-border bg-surface/60 p-5 text-ink-faint transition-colors hover:border-primary/40 hover:text-ink"
    >
      <div className="flex size-10 items-center justify-center rounded-card bg-muted">
        <Plus className="size-5" aria-hidden="true" />
      </div>
      <span className="text-size-13 font-semibold">Ver oferta de cursos</span>
    </Link>
  );
}

export function AlumnoMisCursos() {
  const [searchParams, setSearchParams] = useSearchParams();
  const requestedTab = searchParams.get('tab');
  const tab = TABS.includes(requestedTab) ? requestedTab : 'en-curso';
  const { data: enrollments, isLoading, isError, error, refetch } = useMisCursos();

  const inProgress = (enrollments ?? []).filter(isCourseEnrollmentInProgress);
  const finished = (enrollments ?? []).filter((enrollment) => !isCourseEnrollmentInProgress(enrollment));
  const visible = tab === 'en-curso' ? inProgress : finished;

  function changeTab(nextTab) {
    setSearchParams({ tab: nextTab }, { replace: true });
  }

  return (
    <PageContainer title="Mis cursos" description="Cursos libres en los que estás inscripto.">
      <KpiSegmentedGroup label="Estado de los cursos">
        <KpiFilterChip variant="segmented" label="En curso" count={inProgress.length} pressed={tab === 'en-curso'} onClick={() => changeTab('en-curso')} />
        <KpiFilterChip variant="segmented" label="Terminados" count={finished.length} pressed={tab === 'terminados'} onClick={() => changeTab('terminados')} />
      </KpiSegmentedGroup>

      {isLoading ? (
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
          <Skeleton className="h-44" />
          <Skeleton className="h-44" />
          <Skeleton className="h-44" />
        </div>
      ) : isError ? (
        <LoadErrorState error={error} onRetry={refetch} resource="tus cursos" />
      ) : visible.length === 0 ? (
        <Card>
          {tab === 'en-curso' ? (
            <EmptyState
              icon={BookOpen}
              title="No estás cursando ningún curso"
              description="Explorá la oferta de cursos para inscribirte."
              action={
                <Button asChild variant="primary">
                  <Link to={CATALOG_COURSES_PATH}>Ver oferta de cursos</Link>
                </Button>
              }
            />
          ) : (
            <EmptyState icon={BookOpen} title="Todavía no terminaste ningún curso" description="Cuando completes un curso, aparece en esta pestaña." />
          )}
        </Card>
      ) : (
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {visible.map((enrollment) => (
            <CourseCard key={enrollment.id} enrollment={enrollment} />
          ))}
          {tab === 'en-curso' && <CatalogCard />}
        </div>
      )}
    </PageContainer>
  );
}
