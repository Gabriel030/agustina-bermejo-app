export function buildRegularNotAttendingColumns() {
  return [
    {
      id: 'student',
      header: 'Alumno',
      enableSorting: false,
      meta: { rowHeader: true, cardTitle: true, headerClassName: 'w-[40%]' },
      cell: ({ row }) => (
        <span className="font-bold text-ink">
          {row.original.lastname}, {row.original.name}
        </span>
      ),
    },
    {
      id: 'documentNumber',
      header: 'DNI',
      enableSorting: false,
      meta: { cardBlock: true },
      cell: ({ row }) => <span className="tabular-nums">{row.original.documentNumber}</span>,
    },
    {
      id: 'cohortCode',
      header: 'Cohorte',
      enableSorting: false,
      meta: { cardBlock: true },
      cell: ({ row }) => row.original.cohortCode,
    },
    {
      id: 'entryYear',
      header: 'Año de ingreso',
      enableSorting: false,
      meta: { cardBlock: true },
      cell: ({ row }) => <span className="tabular-nums">{row.original.entryYear}</span>,
    },
  ];
}
