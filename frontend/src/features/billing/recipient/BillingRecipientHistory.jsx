import { EmptyState } from '@/components/EmptyState';
import { LoadErrorState } from '@/components/LoadErrorState';
import { DataTable } from '@/components/table/DataTable';
import { History } from 'lucide-react';
import { buildHistoryRows } from './billingRecipient';

const HISTORY_COLUMNS = [
  { id: 'changedAt', header: 'Cuándo', enableSorting: false, accessorKey: 'changedAt', cell: ({ row }) => <span className="whitespace-nowrap tabular-nums">{row.original.changedAt}</span> },
  { id: 'changedBy', header: 'Quién', enableSorting: false, accessorKey: 'changedBy' },
  { id: 'what', header: 'Qué cambió', enableSorting: false, accessorKey: 'what' },
  { id: 'before', header: 'Antes', enableSorting: false, accessorKey: 'before', cell: ({ row }) => <span className="text-ink-soft">{row.original.before}</span> },
  { id: 'after', header: 'Después', enableSorting: false, accessorKey: 'after' },
  { id: 'reason', header: 'Motivo', enableSorting: false, accessorKey: 'reason', cell: ({ row }) => <span className="text-ink-soft">{row.original.reason ?? '—'}</span> },
];

export function BillingRecipientHistory({ history, identity, studentPersonId }) {
  if (history.isError) {
    return <LoadErrorState bare error={history.error} onRetry={() => history.refetch()} resource="el historial de facturación" />;
  }
  const rows = buildHistoryRows(history.data ?? [], identity, studentPersonId);
  return (
    <DataTable
      columns={HISTORY_COLUMNS}
      data={rows}
      getRowId={(row) => row.id}
      isLoading={history.isLoading}
      minWidth={880}
      caption="Historial de cambios de facturación"
      emptyState={<EmptyState icon={History} title="Todavía no hay cambios" description="El historial aparece cuando se modifiquen estos datos." />}
    />
  );
}
