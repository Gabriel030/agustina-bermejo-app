import { Link, useNavigate } from 'react-router-dom';
import { ArrowRight, BookOpen, Clock } from 'lucide-react';
import { EmptyState } from '@/components/EmptyState';
import { Card } from '@/components/Card';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Skeleton } from '@/components/Skeleton';
import { StatusPill } from '@/components/StatusPill';
import { Button } from '@/components/ui/button';
import { DataTable } from '@/components/table/DataTable';
import { PlanStatusPill } from '@/features/workspace/components/PlanStatusPill';
import { describeSchedule } from '@/features/enrollment';
import { planStatusOf } from '@/features/workspace/lib/studentHome';

const SUBJECT_LINK_CLASS =
  'inline-flex min-h-11 items-center font-semibold text-primary hover:underline';

function subjectPath(sectionEnrollment) {
  return `/alumno/mis-carreras/materias/${sectionEnrollment.id}`;
}

function SubjectStatus({ sectionEnrollment }) {
  const status = planStatusOf(sectionEnrollment);
  if (status === 'waitlisted') {
    return (
      <StatusPill tone="warning" icon={Clock}>
        En lista de espera
      </StatusPill>
    );
  }
  return <PlanStatusPill status={status} />;
}

const SUBJECT_COLUMNS = [
  {
    id: 'subject',
    header: 'Materia',
    accessorFn: (subject) => subject.subjectName,
    cell: ({ row }) => (
      <Link to={subjectPath(row.original)} className={SUBJECT_LINK_CLASS}>
        {row.original.subjectName}
      </Link>
    ),
    meta: { cardTitle: true },
    enableSorting: false,
  },
  {
    id: 'section',
    header: 'Comisión',
    accessorFn: (subject) => subject.sectionName,
    cell: ({ row }) => <span className="whitespace-normal">{row.original.sectionName}</span>,
    enableSorting: false,
  },
  {
    id: 'schedule',
    header: 'Horario',
    accessorFn: (subject) => describeSchedule(subject.slots),
    cell: ({ row }) => <span className="whitespace-normal tabular-nums">{describeSchedule(row.original.slots)}</span>,
    meta: { hideInCard: true },
    enableSorting: false,
  },
  {
    id: 'instructor',
    header: 'Docente',
    accessorFn: (subject) => subject.instructorTitular,
    cell: ({ row }) => <span className="whitespace-normal">{row.original.instructorTitular ?? '—'}</span>,
    meta: { hideInCard: true },
    enableSorting: false,
  },
  {
    id: 'status',
    header: 'Estado',
    accessorFn: (subject) => planStatusOf(subject),
    cell: ({ row }) => <SubjectStatus sectionEnrollment={row.original} />,
    enableSorting: false,
  },
];

export function StudentCurrentSubjects({ subjects, hasProgram, isLoading, isError, error, onRetry }) {
  const navigate = useNavigate();
  let body;
  if (isLoading) {
    body = (
      <div className="flex flex-col gap-2.5" role="status" aria-busy="true">
        <span className="sr-only">Cargando tus materias</span>
        <Skeleton className="h-10" />
        <Skeleton className="h-12" />
        <Skeleton className="h-12" />
      </div>
    );
  } else if (isError) {
    body = <LoadErrorState bare distinguishForbidden error={error} resource="tus materias" onRetry={onRetry} />;
  } else {
    const emptyState = (
      <EmptyState
        icon={BookOpen}
        title="Sin materias en curso"
        description={hasProgram ? 'Inscribite a una materia desde tu plan de estudio.' : 'Cuando te matricules en una carrera, tus materias aparecen acá.'}
        action={hasProgram && (
          <Button asChild variant="outline" className="h-11">
            <Link to="/alumno/mis-carreras">Ver plan de estudio</Link>
          </Button>
        )}
      />
    );
    body = (
      <DataTable
        columns={SUBJECT_COLUMNS}
        data={subjects}
        onRowClick={(subject) => navigate(subjectPath(subject))}
        getRowId={(subject) => subject.id}
        caption="Materias en curso"
        emptyState={emptyState}
      />
    );
  }

  return (
    <Card className="flex flex-col gap-3 p-5" aria-labelledby="student-subjects-title">
      <div className="flex items-center justify-between gap-2">
        <h2 id="student-subjects-title" className="flex items-center gap-2 font-heading text-size-15 font-semibold text-ink">
          <BookOpen className="h-4 w-4" aria-hidden="true" />
          Mis materias
        </h2>
        <Link to="/alumno/mis-carreras" className="inline-flex min-h-11 items-center gap-1 text-size-12 font-bold text-primary hover:underline">
          Plan de estudio
          <ArrowRight className="h-3.5 w-3.5" aria-hidden="true" />
        </Link>
      </div>
      {body}
    </Card>
  );
}
