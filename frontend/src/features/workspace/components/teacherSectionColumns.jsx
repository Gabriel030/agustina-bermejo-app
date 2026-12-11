import { Link } from 'react-router-dom';
import { StatusPill } from '@/components/StatusPill';
import { CommissionCell, StudentsHeader } from './TeacherSectionCells';
import {
  CLOSURE_STATUS,
  PENDING_KINDS,
  nextClassLabel,
  pendingAction,
  pendingDetail,
  repeatingLabel,
  resultLabel,
  slotLabel,
} from '../lib/teacherSections';

const EMPTY = <span className="text-ink-faint">—</span>;

export const CURRENT_COLUMNS = [
  {
    id: 'commission',
    header: 'Comisión',
    enableSorting: false,
    meta: { rowHeader: true, cardTitle: true, headerClassName: 'w-[30%]' },
    cell: ({ row }) => <CommissionCell row={row.original} tab="current" />,
  },
  {
    id: 'career',
    header: 'Carrera',
    enableSorting: false,
    meta: { headerClassName: 'w-[14%]' },
    cell: ({ row }) => <span className="whitespace-normal">{row.original.careerName}</span>,
  },
  {
    id: 'schedule',
    header: 'Horario y aula',
    enableSorting: false,
    meta: { cardBlock: true, headerClassName: 'w-[20%]' },
    cell: ({ row }) => {
      const next = nextClassLabel(row.original.nextClass);
      return (
        <div className="flex flex-col whitespace-normal">
          {row.original.slots.length === 0 && EMPTY}
          {row.original.slots.map((slot, index) => (
            <span key={index}>{slotLabel(slot)}</span>
          ))}
          {next && <span className="text-size-12 text-ink-faint">Próxima clase: {next}</span>}
        </div>
      );
    },
  },
  {
    id: 'students',
    header: StudentsHeader,
    enableSorting: false,
    meta: { headerClassName: 'w-[10%]' },
    cell: ({ row }) => (
      <div className="flex flex-col">
        <span className="tabular-nums">
          {row.original.studentCount}
          <span className="md:hidden"> alumnos</span>
        </span>
        {row.original.repeatingCount > 0 && (
          <span className="text-size-12 text-ink-faint">{repeatingLabel(row.original.repeatingCount)}</span>
        )}
      </div>
    ),
  },
  {
    id: 'pending',
    header: 'Pendiente',
    enableSorting: false,
    meta: { cardAction: true, headerClassName: 'w-[26%]' },
    cell: ({ row }) => {
      const kind = PENDING_KINDS[row.original.pending.kind];
      const detail = pendingDetail(row.original.pending);
      const action = pendingAction(row.original);
      return (
        <div className="flex flex-col items-start gap-1 whitespace-normal">
          <StatusPill tone={kind.tone}>{kind.label}</StatusPill>
          {detail && <span className="text-size-12 text-ink-faint">{detail}</span>}
          {action && (
            <Link
              to={action.to}
              aria-label={`${action.label}: ${row.original.subjectName} · ${row.original.sectionName}`}
              className="inline-flex min-h-11 items-center font-bold text-primary hover:underline md:min-h-0"
            >
              {action.label}
            </Link>
          )}
        </div>
      );
    },
  },
];

export const HISTORY_COLUMNS = [
  {
    id: 'commission',
    header: 'Comisión',
    enableSorting: false,
    meta: { rowHeader: true, cardTitle: true, headerClassName: 'w-[36%]' },
    cell: ({ row }) => <CommissionCell row={row.original} tab="history" />,
  },
  {
    id: 'term',
    header: 'Período',
    enableSorting: false,
    meta: { headerClassName: 'w-[16%]' },
    cell: ({ row }) => row.original.termName,
  },
  {
    id: 'students',
    header: 'Alumnos',
    enableSorting: false,
    meta: { headerClassName: 'w-[10%]' },
    cell: ({ row }) => <span className="tabular-nums">{row.original.studentCount}</span>,
  },
  {
    id: 'result',
    header: 'Resultado',
    enableSorting: false,
    meta: { cardBlock: true, headerClassName: 'w-[24%]' },
    cell: ({ row }) => <span className="whitespace-normal">{resultLabel(row.original.result)}</span>,
  },
  {
    id: 'closure',
    header: 'Cierre',
    enableSorting: false,
    meta: { headerClassName: 'w-[14%]' },
    cell: ({ row }) => {
      const status = CLOSURE_STATUS[row.original.closureStatus];
      return status ? <StatusPill tone={status.tone}>{status.label}</StatusPill> : EMPTY;
    },
  },
];
