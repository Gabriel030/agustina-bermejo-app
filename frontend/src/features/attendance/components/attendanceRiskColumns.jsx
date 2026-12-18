import { Link } from 'react-router-dom';
import { ProgressBar } from '@/components/ProgressBar';
import { StatusPill } from '@/components/StatusPill';
import {
  ATTENDANCE_RISK_STATUS,
  attendanceRiskAbsenceSummary,
  attendanceRiskStudentLabel,
  attendanceRiskSubjectLabel,
  formatClassDate,
  formatDocumentNumber,
  roundedAbsencePercent,
} from '../lib/attendanceRiskList';

export function buildAttendanceRiskColumns(basePath) {
  return [
    {
      id: 'student',
      header: 'Alumno',
      accessorFn: attendanceRiskStudentLabel,
      meta: { rowHeader: true, cardTitle: true, filterable: true, filterType: 'text', filterTitle: 'Alumno', headerClassName: 'w-[20%]' },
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
      header: 'Materia y comisión',
      accessorFn: attendanceRiskSubjectLabel,
      meta: { cardBlock: true, filterable: true, filterType: 'text', filterTitle: 'Materia y comisión', headerClassName: 'w-[18%]' },
      cell: ({ row }) => (
        <div className="flex min-w-0 flex-col whitespace-normal">
          <span className="font-semibold text-ink">{row.original.subjectName}</span>
          <span className="text-size-12 text-ink-soft">{row.original.sectionName}</span>
        </div>
      ),
    },
    {
      id: 'program',
      header: 'Carrera',
      accessorFn: (item) => item.programName,
      meta: { cardBlock: true, filterable: true, filterTitle: 'Carrera', headerClassName: 'w-[14%]' },
      cell: ({ row }) => <span className="whitespace-normal text-ink-soft">{row.original.programName}</span>,
    },
    {
      id: 'absences',
      header: 'Inasistencias',
      accessorFn: (item) => item.absencePercent,
      meta: { cardBlock: true, headerClassName: 'w-[20%]' },
      cell: ({ row }) => {
        const item = row.original;
        return (
          <div className="flex min-w-0 flex-col gap-1.5">
            <ProgressBar
              value={roundedAbsencePercent(item.absencePercent)}
              markerValue={item.maxAbsencePercent}
              showValue={false}
              ariaLabel="Inasistencias"
              tone={ATTENDANCE_RISK_STATUS[item.risk]?.progressTone}
            />
            <span className="text-size-12 tabular-nums text-ink-soft">{attendanceRiskAbsenceSummary(item)}</span>
          </div>
        );
      },
    },
    {
      id: 'remaining',
      header: 'Restantes',
      accessorFn: (item) => item.remainingAbsences,
      meta: { align: 'right', filterable: true, filterTitle: 'Restantes', headerClassName: 'w-[9%]' },
      cell: ({ row }) => <span className="tabular-nums">{row.original.remainingAbsences}</span>,
    },
    {
      id: 'lastClass',
      header: 'Última clase',
      accessorFn: (item) => item.lastClassDate ?? '',
      meta: { filterable: true, filterType: 'range', rangeKind: 'date', filterTitle: 'Última clase', headerClassName: 'w-[10%]' },
      cell: ({ row }) => (
        <time dateTime={row.original.lastClassDate} className="tabular-nums">
          {formatClassDate(row.original.lastClassDate)}
        </time>
      ),
    },
    {
      id: 'status',
      header: 'Estado',
      accessorFn: (item) => ATTENDANCE_RISK_STATUS[item.risk]?.pillLabel ?? '',
      meta: { headerClassName: 'w-[12%]' },
      cell: ({ row }) => {
        const status = ATTENDANCE_RISK_STATUS[row.original.risk];
        return (
          <StatusPill tone={status?.tone ?? 'neutral'} className="whitespace-nowrap">
            {status?.pillLabel}
          </StatusPill>
        );
      },
    },
  ];
}
