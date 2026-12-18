import { StatusMatrixCell } from '@/features/reports/components/StatusMatrixCell';

export function buildStatusMatrixColumns(subjects) {
  return [
    {
      id: 'student',
      header: 'Alumno',
      enableSorting: false,
      meta: { rowHeader: true, cardTitle: true, headerClassName: 'w-[20%]' },
      cell: ({ row }) => (
        <div className="flex min-w-0 flex-col whitespace-normal">
          <span className="font-bold text-ink">
            {row.original.lastname}, {row.original.name}
          </span>
          <span className="text-size-12 text-ink-faint">
            {row.original.cohortCode} · ingreso <span className="tabular-nums">{row.original.entryYear}</span>
          </span>
        </div>
      ),
    },
    ...subjects.map((subject, index) => ({
      id: `subject-${subject.subjectId}`,
      header: subject.name,
      enableSorting: false,
      meta: { cardBlock: true },
      cell: ({ row }) => <StatusMatrixCell status={row.original.cells[index]} />,
    })),
    {
      id: 'approvedCount',
      header: 'Aprobadas',
      enableSorting: false,
      meta: { align: 'right', cardBlock: true, headerClassName: 'w-[10%]' },
      cell: ({ row }) => <span className="tabular-nums">{row.original.approvedCount}</span>,
    },
  ];
}
