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
      enableSorting: false,
      meta: { rowHeader: true, cardTitle: true, headerClassName: 'w-[34%]' },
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
      id: 'instructor',
      header: 'Docente',
      enableSorting: false,
      accessorFn: (item) => firstInstructorLabel(item.instructorNames),
      meta: { headerClassName: 'w-[18%]' },
      cell: ({ row }) => (
        <span className="block truncate" title={row.original.instructorNames.join(', ')}>
          {firstInstructorLabel(row.original.instructorNames)}
        </span>
      ),
    },
    {
      id: 'term',
      header: 'Término',
      enableSorting: false,
      accessorFn: (item) => String(item.termId),
      meta: { filterable: true, filterSingle: true, filterTitle: 'término', keepOrder: true, headerClassName: 'w-[16%]' },
      cell: ({ row }) => <span className="text-ink-soft">{row.original.termLabel ?? '—'}</span>,
    },
    {
      id: 'students',
      header: 'Alumnos',
      enableSorting: false,
      meta: { align: 'right', headerClassName: 'w-[9%]' },
      cell: ({ row }) => <span className="tabular-nums">{row.original.studentCount}</span>,
    },
    {
      id: 'status',
      header: 'Estado',
      enableSorting: false,
      meta: { headerClassName: 'w-[16%]' },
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
