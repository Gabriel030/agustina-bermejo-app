import { Link } from 'react-router-dom';
import { SectionCode } from '@/components/SectionCode';
import { Button } from '@/components/ui/button';
import { ClosureStatusPill } from './ClosureStatusPill';
import { closureSheetLinkLabel, closureSheetPath, firstInstructorLabel } from '../lib/closureList';

export function buildClosureListColumns(role, from) {
  return [
    {
      id: 'section',
      header: 'Comisión',
      accessorFn: (item) => item.subjectName,
      meta: { rowHeader: true, cardTitle: true, filterable: true, filterType: 'text', filterTitle: 'comisión', headerClassName: 'w-[28%]' },
      cell: ({ row }) => (
        <div className="flex min-w-0 flex-col whitespace-normal">
          <Link
            to={closureSheetPath(role, row.original)}
            state={{ from }}
            aria-label={closureSheetLinkLabel(row.original)}
            className="font-bold text-ink hover:underline"
          >
            {row.original.subjectName}
          </Link>
          <span className="text-size-12 text-ink-soft">{row.original.sectionName}</span>
          <SectionCode code={row.original.code} className="text-size-12" />
        </div>
      ),
    },
    {
      id: 'term',
      header: 'Término',
      accessorFn: (item) => String(item.termId),
      meta: { filterable: true, filterSingle: true, filterTitle: 'término', keepOrder: true, headerClassName: 'w-[16%]' },
      cell: ({ row }) => <span className="text-ink-soft">{row.original.termLabel ?? '—'}</span>,
    },
    {
      id: 'instructor',
      header: 'Docente',
      accessorFn: (item) => firstInstructorLabel(item.instructorNames),
      meta: { filterable: true, filterType: 'text', filterTitle: 'docente', headerClassName: 'w-[16%]' },
      cell: ({ row }) => (
        <span className="block truncate" title={row.original.instructorNames.join(', ')}>
          {firstInstructorLabel(row.original.instructorNames)}
        </span>
      ),
    },
    {
      id: 'students',
      header: 'Alumnos',
      accessorFn: (item) => item.studentCount,
      meta: { align: 'right', filterable: true, filterType: 'range', rangeKind: 'days', filterTitle: 'alumnos', headerClassName: 'w-[9%]' },
      cell: ({ row }) => <span className="tabular-nums">{row.original.studentCount}</span>,
    },
    {
      id: 'graded',
      header: 'Notas cargadas',
      enableSorting: false,
      meta: { align: 'right', headerClassName: 'w-[11%]' },
      cell: ({ row }) => (
        <span className="tabular-nums">
          {row.original.gradedCount} de {row.original.studentCount}
        </span>
      ),
    },
    {
      id: 'status',
      header: 'Estado',
      accessorFn: (item) => item.status,
      meta: { filterable: true, filterSingle: true, filterTitle: 'estado', keepOrder: true, headerClassName: 'w-[16%]' },
      cell: ({ row }) => <ClosureStatusPill status={row.original.status} />,
    },
    {
      id: 'actions',
      header: '',
      enableSorting: false,
      meta: { align: 'right', cardAction: true, headerClassName: 'w-[14%]' },
      cell: ({ row }) =>
        row.original.status === 'TEACHER_CONFIRMED' ? (
          <Button asChild variant="outline" size="sm" className="max-md:h-11 max-md:w-full">
            <Link to={closureSheetPath(role, row.original)} state={{ from }}>
              Cerrar comisión
            </Link>
          </Button>
        ) : null,
    },
  ];
}
