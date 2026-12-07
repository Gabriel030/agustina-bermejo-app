import { Link } from 'react-router-dom';
import { ChevronRight } from 'lucide-react';
import { ProgressBar } from '@/components/ProgressBar';
import { StatusPill } from '@/components/StatusPill';
import {
  ATTENDANCE_RISK_STATUS,
  attendanceRiskStudentLabel,
  formatAbsencePercent,
  formatClassDate,
  formatDocumentNumber,
  roundedAbsencePercent,
} from '../lib/attendanceRiskList';

export function buildAttendanceRiskColumns(basePath) {
  return [
    {
      id: 'student',
      header: 'Alumno',
      enableSorting: false,
      meta: { rowHeader: true, cardTitle: true, headerClassName: 'w-[20%]' },
      cell: ({ row }) => {
        const item = row.original;
        return (
          <div className="flex min-w-0 flex-col whitespace-normal">
            <Link
              to={`${basePath}/alumnos/${item.studentId}`}
              aria-label={`Ver detalle de ${attendanceRiskStudentLabel(item)}, ${item.subjectName}`}
              className="font-bold text-ink hover:underline"
            >
              {attendanceRiskStudentLabel(item)}
            </Link>
            <span className="text-size-12 tabular-nums text-ink-faint">DNI {formatDocumentNumber(item.documentNumber)}</span>
          </div>
        );
      },
    },
    {
      id: 'subject',
      header: () => 'Materia y comisión',
      enableSorting: false,
      meta: { cardBlock: true, headerClassName: 'w-[20%]' },
      cell: ({ row }) => (
        <div className="flex min-w-0 flex-col whitespace-normal">
          <span className="font-semibold text-ink">{row.original.subjectName}</span>
          <span className="text-size-12 text-ink-soft">
            {row.original.sectionName} · {row.original.programName}
          </span>
        </div>
      ),
    },
    {
      id: 'absences',
      header: () => 'Inasistencias',
      enableSorting: false,
      meta: { cardBlock: true, headerClassName: 'w-[21%]' },
      cell: ({ row }) => {
        const item = row.original;
        return (
          <div className="flex min-w-0 flex-col gap-1.5">
            <ProgressBar
              value={roundedAbsencePercent(item.absencePercent)}
              ariaLabel="Inasistencias"
              tone={ATTENDANCE_RISK_STATUS[item.risk]?.progressTone}
            />
            <span className="text-size-12 tabular-nums text-ink-soft">
              {item.countableAbsences} de {item.classesHeld} clases · máx. {formatAbsencePercent(item.maxAbsencePercent)}
            </span>
          </div>
        );
      },
    },
    {
      id: 'remaining',
      header: 'Restantes',
      enableSorting: false,
      meta: { align: 'right', hideInCard: true, headerClassName: 'w-[8%]' },
      cell: ({ row }) => <span className="tabular-nums">{row.original.remainingAbsences}</span>,
    },
    {
      id: 'lastClass',
      header: 'Última clase',
      enableSorting: false,
      meta: { headerClassName: 'w-[12%]' },
      cell: ({ row }) => (
        <time dateTime={row.original.lastClassDate} className="tabular-nums">
          {formatClassDate(row.original.lastClassDate)}
        </time>
      ),
    },
    {
      id: 'status',
      header: () => 'Estado',
      enableSorting: false,
      meta: { headerClassName: 'w-[15%]' },
      cell: ({ row }) => {
        const status = ATTENDANCE_RISK_STATUS[row.original.risk];
        return (
          <StatusPill tone={status?.tone ?? 'neutral'} className="whitespace-nowrap">
            {status?.pillLabel}
          </StatusPill>
        );
      },
    },
    {
      id: 'open',
      header: '',
      enableSorting: false,
      meta: { hideInCard: true, headerClassName: 'w-[4%]' },
      cell: () => <ChevronRight className="size-4 text-ink-faint" aria-hidden="true" />,
    },
  ];
}
