import { useMemo } from 'react';
import { DataTable } from '@/components/table/DataTable';
import { formatDateTime } from '@/lib/billing';

const COLUMNS = [
  {
    id: 'name',
    header: 'Nombre',
    accessorFn: (registrant) => registrant.displayName,
    meta: { cardTitle: true, filterable: true, filterType: 'text', filterTitle: 'nombre', headerClassName: 'min-w-[200px]' },
    cell: ({ row }) => <span className="font-bold text-ink">{row.original.displayName}</span>,
  },
  {
    id: 'email',
    header: 'Correo',
    accessorFn: (registrant) => registrant.email,
    meta: { filterable: true, filterType: 'text', filterTitle: 'correo' },
    cell: ({ row }) => <span className="text-ink-soft [overflow-wrap:anywhere]">{row.original.email}</span>,
  },
  {
    id: 'registeredAt',
    header: 'Inscripto el',
    accessorFn: (registrant) => registrant.registeredAt.slice(0, 10),
    sortingFn: (a, b) => a.original.registeredAt.localeCompare(b.original.registeredAt),
    meta: { filterable: true, filterType: 'range', rangeKind: 'date', filterTitle: 'fecha' },
    cell: ({ row }) => <span className="tabular-nums text-ink-soft">{formatDateTime(row.original.registeredAt)}</span>,
  },
];

export function RegistrantsList({ registrants, emptyState }) {
  const data = useMemo(() => registrants, [registrants]);
  return (
    <DataTable
      columns={COLUMNS}
      data={data}
      getRowId={(registrant) => registrant.email}
      initialSorting={[{ id: 'registeredAt', desc: false }]}
      minWidth={640}
      caption="Inscriptos de la reunión"
      emptyState={emptyState}
      filteredEmptyState={emptyState}
    />
  );
}
