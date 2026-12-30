import { Link } from 'react-router-dom';
import { Card } from '@/components/Card';
import { DataTable } from '@/components/table/DataTable';
import { EmptyState } from '@/components/EmptyState';
import { Skeleton } from '@/components/Skeleton';
import { LoadErrorState } from '@/components/LoadErrorState';
import { useCan } from '@/hooks/useCan';
import { formatearFecha } from '@/lib/comisiones';
import { useReviewBasePath } from '@/features/enrollment/hooks/useReviewBasePath';
import { usePendingApplications } from '@/features/enrollment/hooks/useApplicationReview';
import { usePendingCourseWithdrawalRequests } from '@/features/enrollment/hooks/useCourseWithdrawalRequests';
import { useProgramWaitlistSummary, useWaitlistQueue } from '@/features/enrollment/hooks/useWaitlists';
import { waitlistPath } from '@/features/enrollment/lib/waitlist';

const APPLICATION_ROLE_PATHS = ['/administrativo', '/preceptor', '/subdirector'];
const ROW_LIMIT = 5;
const LINK_CLASS = 'inline-flex min-h-11 items-center text-size-13 font-semibold text-primary underline';

function Counter({ label, value, to, linkLabel }) {
  return (
    <div>
      <p className="text-size-12 font-bold uppercase tracking-widest text-ink-faint">{label}</p>
      <p className="font-heading text-size-20 font-bold tabular-nums text-ink">{value}</p>
      {to && value > 0 && (
        <Link to={to} className={LINK_CLASS}>
          {linkLabel}
        </Link>
      )}
    </div>
  );
}

function buildColumns(personHeader, reviewLabel) {
  return [
    {
      id: 'person',
      header: personHeader,
      accessorFn: (row) => row.person,
      enableSorting: false,
      meta: { cardTitle: true },
      cell: ({ row }) => <span className="whitespace-normal break-words font-semibold text-ink">{row.original.person}</span>,
    },
    {
      id: 'requestedAt',
      header: 'Pedido',
      accessorFn: (row) => row.requestedAt,
      enableSorting: false,
      cell: ({ row }) => <span className="tabular-nums text-ink">{formatearFecha(row.original.requestedAt.slice(0, 10))}</span>,
    },
    {
      id: 'review',
      header: '',
      enableSorting: false,
      meta: { align: 'right' },
      cell: ({ row }) =>
        row.original.to && (
          <Link to={row.original.to} aria-label={`${reviewLabel} ${row.original.person}`} className={LINK_CLASS}>
            Revisar
          </Link>
        ),
    },
  ];
}

function PendingTable({ caption, personHeader, rows, total, reviewLabel }) {
  if (rows.length === 0) return null;
  return (
    <div className="flex flex-col gap-1">
      <DataTable
        compact
        caption={caption}
        columns={buildColumns(personHeader, reviewLabel)}
        data={rows}
        getRowId={(row) => String(row.id)}
        minWidth={420}
        emptyState={<EmptyState title="No hay pedidos pendientes" />}
      />
      {total > rows.length && (
        <p className="text-size-12 text-ink-faint">
          Se muestran {rows.length} de {total}.
        </p>
      )}
    </div>
  );
}

function SectionCard({ queries, children }) {
  const active = queries.filter(Boolean);
  const failed = active.find((query) => query.isError);
  let content = children;
  if (failed) {
    content = (
      <LoadErrorState
        bare
        error={failed.error}
        onRetry={() => active.forEach((query) => query.refetch())}
        resource="las solicitudes y la lista de espera"
      />
    );
  } else if (active.some((query) => query.isLoading)) {
    content = <Skeleton rows={3} />;
  }
  return (
    <Card className="p-4">
      <section aria-label="Solicitudes y espera" className="flex flex-col gap-3">
        <h2 className="text-size-14 font-semibold text-ink">Solicitudes y espera</h2>
        {content}
      </section>
    </Card>
  );
}

function CourseSection({ courseId, showWithdrawals, showWaitlist }) {
  const basePath = useReviewBasePath();
  const withdrawals = usePendingCourseWithdrawalRequests(courseId, showWithdrawals);
  const waitlist = useWaitlistQueue(showWaitlist ? 'COURSE' : null, courseId);
  const inbox = `${basePath}/inscripciones/bajas-de-curso?courseId=${courseId}`;
  const requests = withdrawals.data ?? [];

  return (
    <SectionCard queries={[showWithdrawals && withdrawals, showWaitlist && waitlist]}>
      <div className="grid gap-3 sm:grid-cols-2">
        {showWithdrawals && (
          <Counter label="Bajas pedidas" value={requests.length} to={inbox} linkLabel="Ver en Bajas de curso" />
        )}
        {showWaitlist && (
          <Counter
            label="En lista de espera"
            value={waitlist.data?.waiting ?? 0}
            to={`${basePath}/${waitlistPath('COURSE', courseId)}`}
            linkLabel="Ver lista de espera"
          />
        )}
      </div>
      {showWithdrawals && (
        <PendingTable
          caption="Bajas pedidas"
          personHeader="Alumno"
          reviewLabel="Revisar el pedido de"
          total={requests.length}
          rows={requests.slice(0, ROW_LIMIT).map((request) => ({
            id: request.id,
            person: request.studentName,
            requestedAt: request.requestedAt,
            to: inbox,
          }))}
        />
      )}
    </SectionCard>
  );
}

function ProgramSection({ programId, showApplications, showWaitlist }) {
  const basePath = useReviewBasePath();
  const applications = usePendingApplications({ enabled: showApplications });
  const waitlist = useProgramWaitlistSummary(programId, { enabled: showWaitlist });
  const linksApplications = APPLICATION_ROLE_PATHS.includes(basePath);
  const requests = (applications.data ?? []).filter((application) => String(application.programId) === String(programId));

  return (
    <SectionCard queries={[showApplications && applications, showWaitlist && waitlist]}>
      <div className="grid gap-3 sm:grid-cols-2">
        {showApplications && (
          <Counter
            label="Solicitudes de ingreso pendientes"
            value={requests.length}
            to={linksApplications ? `${basePath}/solicitudes-de-ingreso?programId=${programId}` : null}
            linkLabel="Ver en Solicitudes de ingreso"
          />
        )}
        {showWaitlist && (
          <Counter
            label="En lista de espera"
            value={waitlist.data?.waiting ?? 0}
            to={`${basePath}/inscripciones/listas-de-espera?programId=${programId}`}
            linkLabel="Ver lista de espera"
          />
        )}
      </div>
      {showApplications && (
        <PendingTable
          caption="Solicitudes de ingreso pendientes"
          personHeader="Aspirante"
          reviewLabel="Revisar la solicitud de"
          total={requests.length}
          rows={requests.slice(0, ROW_LIMIT).map((application) => ({
            id: application.id,
            person: application.studentFullName,
            requestedAt: application.requestedAt,
            to: linksApplications ? `${basePath}/solicitudes-de-ingreso/${application.id}` : null,
          }))}
        />
      )}
    </SectionCard>
  );
}

export function CourseRequestsAndWaitlistCard({ courseId }) {
  const showWithdrawals = useCan('enrollment.read_course_enrollments');
  const showWaitlist = useCan('enrollment.read_waitlists');
  if (!showWithdrawals && !showWaitlist) return null;
  return <CourseSection courseId={courseId} showWithdrawals={showWithdrawals} showWaitlist={showWaitlist} />;
}

export function ProgramRequestsAndWaitlistCard({ programId }) {
  const showApplications = useCan('enrollment.read_program_applications');
  const showWaitlist = useCan('enrollment.read_waitlists');
  if (!showApplications && !showWaitlist) return null;
  return <ProgramSection programId={programId} showApplications={showApplications} showWaitlist={showWaitlist} />;
}
