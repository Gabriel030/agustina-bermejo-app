import { EmptyState } from '@/components/EmptyState';
import { DataTable } from '@/components/table/DataTable';
import { OtherCohortMark } from '@/components/OtherCohortMark';
import { RepeaterMark } from '@/components/RepeaterMark';
import { StatusPill } from '@/components/StatusPill';
import { Checkbox } from '@/components/ui/checkbox';
import { StatusButtons } from '@/features/attendance/components/AttendanceStudentRow';
import { attendanceRisk } from '@/features/attendance/lib/attendanceRisk';
import { STATUS_BY_VALUE, UNMARKED_STATUS } from '@/features/attendance/lib/attendanceStatuses';
import { otherCohortCode, referenceCohort } from '@/lib/cohortReference';

function buildColumns({ statuses, selected, isLocked, onToggle, cohort }) {
  return [
    {
      id: 'student',
      header: 'Alumno',
      accessorKey: 'studentName',
      meta: { cardTitle: true },
      cell: ({ row }) => (
        <span className="flex flex-wrap items-center gap-3 font-heading text-size-14 font-semibold text-ink">
          <span onClick={(event) => event.stopPropagation()}>
            <Checkbox
              checked={selected.has(row.original.enrollmentId)}
              disabled={isLocked(row.original.enrollmentId)}
              onCheckedChange={() => onToggle(row.original.enrollmentId)}
              aria-label={`Seleccionar a ${row.original.studentName}`}
            />
          </span>
          {row.original.studentName}
          <RepeaterMark attemptNumber={row.original.attemptNumber} />
          <OtherCohortMark cohortCode={otherCohortCode(row.original, cohort)} />
        </span>
      ),
    },
    {
      id: 'absences',
      header: 'Inasistencias',
      enableSorting: false,
      cell: ({ row }) => {
        const risk = attendanceRisk(row.original);
        return (
          <span className="flex flex-wrap items-center gap-2 text-size-12-5 tabular-nums text-ink-faint">
            {risk.text}
            {risk.pill && <StatusPill tone={risk.level}>{risk.pill}</StatusPill>}
          </span>
        );
      },
    },
    {
      id: 'status',
      header: 'Asistencia',
      enableSorting: false,
      cell: ({ row }) => {
        const status = STATUS_BY_VALUE[statuses[row.original.enrollmentId]] ?? UNMARKED_STATUS;
        return <StatusPill tone={status.tone} icon={status.icon}>{status.label}</StatusPill>;
      },
    },
  ];
}

export function CoveringRosterTable({ students, statuses, selected, isLocked, onToggle, onChangeStatus }) {
  const columns = buildColumns({ statuses, selected, isLocked, onToggle, cohort: referenceCohort(students) });
  return (
    <DataTable
      compact
      mobileLayout="cards"
      columns={columns}
      data={students}
      getRowId={(student) => String(student.enrollmentId)}
      expandOnRowClick
      emptyState={<EmptyState title="No hay alumnos para mostrar" />}
      expandLabel={(student) => `Marcar asistencia de ${student.studentName}`}
      renderExpanded={(row) => (
        <div className="max-w-md md:px-2 md:py-2">
          <StatusButtons
            student={row.original}
            status={statuses[row.original.enrollmentId]}
            onChangeStatus={onChangeStatus}
            locked={isLocked(row.original.enrollmentId)}
          />
        </div>
      )}
    />
  );
}
