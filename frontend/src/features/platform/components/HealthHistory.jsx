import { History } from 'lucide-react';
import { EmptyState } from '@/components/EmptyState';
import { DataTable } from '@/components/table/DataTable';
import { eventMomentText, transitionText } from '@/features/platform/lib/instanceHealth';

const NO_REASONS = '—';

const COLUMNS = [
  { id: 'at', header: 'Cuándo', accessorFn: (event) => event.at, meta: { cardTitle: true }, cell: ({ row }) => <span className="tabular-nums">{eventMomentText(row.original)}</span> },
  { id: 'change', header: 'Cambio', accessorFn: (event) => transitionText(event), meta: { cardBlock: true } },
  {
    id: 'reasons',
    header: 'Motivo',
    accessorFn: (event) => event.reasons.join(' · '),
    meta: { cardBlock: true },
    cell: ({ row }) => <span className="whitespace-normal">{row.original.reasons.join(' · ') || NO_REASONS}</span>,
  },
];

export function HealthHistory({ events }) {
  return (
    <section aria-label="Historial de estados" className="flex flex-col gap-3">
      <h3 className="font-heading text-size-16 font-semibold text-ink">Historial de estados</h3>
      <DataTable
        compact
        columns={COLUMNS}
        data={events}
        getRowId={(event) => `${event.at}-${event.toState}`}
        caption="Historial de estados"
        emptyState={<EmptyState icon={History} title="Todavía no hubo cambios de estado" />}
        minWidth={520}
      />
    </section>
  );
}
