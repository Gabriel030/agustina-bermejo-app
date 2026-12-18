import { StatusPill } from '@/components/StatusPill';
import { formatDateTime } from '@/lib/billing';
import { EXAM_BOARD_STATUS, examBoardSubject } from '../lib/examBoardList';

export function buildExamBoardListColumns() {
  return [
    {
      id: 'subject',
      header: 'Materia',
      accessorFn: examBoardSubject,
      meta: { cardTitle: true, headerClassName: 'min-w-[200px]', filterable: true, filterType: 'text', filterTitle: 'materia' },
      cell: ({ row }) => <span className="font-heading text-size-14 font-semibold text-ink">{examBoardSubject(row.original)}</span>,
    },
    {
      id: 'examDate',
      header: 'Fecha y hora',
      accessorFn: (board) => board.examDate,
      meta: { filterable: true, filterType: 'range', rangeKind: 'date', filterTitle: 'fecha' },
      cell: ({ row }) => <span className="text-size-13 text-ink">{formatDateTime(row.original.examDate)}</span>,
    },
    {
      id: 'classroom',
      header: 'Aula',
      accessorFn: (board) => board.classroom ?? '',
      meta: { filterable: true, filterType: 'text', filterTitle: 'aula' },
      cell: ({ row }) => <span className="text-size-13 text-ink">{row.original.classroom || '—'}</span>,
    },
    {
      id: 'registeredCount',
      header: 'Inscriptos',
      accessorFn: (board) => board.registeredCount ?? 0,
      meta: { align: 'right', filterable: true, filterTitle: 'inscriptos' },
      cell: ({ row }) => (
        <span className="text-size-13 tabular-nums text-ink">{row.original.registeredCount ?? '—'}</span>
      ),
    },
    {
      id: 'status',
      header: 'Estado',
      accessorFn: (board) => board.status,
      meta: { filterable: true, filterTitle: 'estado', filterLabel: (value) => EXAM_BOARD_STATUS[value]?.label ?? value },
      cell: ({ row }) => {
        const status = EXAM_BOARD_STATUS[row.original.status];
        return <StatusPill tone={status?.tone ?? 'neutral'}>{status?.label ?? row.original.status}</StatusPill>;
      },
    },
  ];
}
