import { useState } from 'react';
import { Layers } from 'lucide-react';
import { Card } from '@/components/Card';
import { EmptyState } from '@/components/EmptyState';
import { InfoTip } from '@/components/InfoTip';
import { StatusPill } from '@/components/StatusPill';
import { DataTable } from '@/components/table/DataTable';
import { useAuth } from '@/context/AuthContext';
import { formatDate, formatMoney } from '@/lib/billing';
import { moneyValue } from '@/lib/utils';
import { useStudentCreditAllocations } from '../hooks/useCreditAllocations';
import { AllocationActionsMenu } from './AllocationActionsMenu';
import { UndoAllocationDialog } from './UndoAllocationDialog';
import { isUndoable } from './creditAllocations';

function AllocationStatus({ allocation }) {
  return allocation.undone ? (
    <StatusPill tone="neutral">Deshecha el {formatDate(allocation.undoneOn)}</StatusPill>
  ) : (
    <StatusPill tone="success">Vigente</StatusPill>
  );
}

function buildColumns({ isDirector, onUndo }) {
  const columns = [
    {
      id: 'allocatedOn',
      header: 'Fecha',
      accessorFn: (allocation) => allocation.allocatedOn,
      cell: ({ row }) => (
        <div className="flex flex-col">
          <span className="font-medium text-ink">{formatDate(row.original.allocatedOn)}</span>
          <span className="text-xs text-ink-faint">Imputación #{row.original.allocationId}</span>
        </div>
      ),
    },
    {
      id: 'invoice',
      header: 'Factura',
      accessorFn: (allocation) => allocation.invoiceNumber,
      enableSorting: false,
      cell: ({ row }) => (
        <div className="flex flex-col">
          <span className="text-ink">{row.original.invoiceNumber}</span>
          <span className="text-xs text-ink-faint">{row.original.invoiceConcept}</span>
        </div>
      ),
    },
    {
      id: 'amount',
      header: 'Importe',
      accessorFn: (allocation) => moneyValue(allocation.amount),
      cell: ({ row }) => <span className="font-semibold tabular-nums text-ink">{formatMoney(row.original.amount)}</span>,
      meta: { align: 'right' },
    },
    {
      id: 'status',
      header: 'Estado',
      accessorFn: (allocation) => (allocation.undone ? 'UNDONE' : 'CURRENT'),
      enableSorting: false,
      cell: ({ row }) => <AllocationStatus allocation={row.original} />,
    },
  ];
  if (!isDirector) return columns;
  return [
    ...columns,
    {
      id: 'actions',
      header: () => <span className="sr-only">Acciones</span>,
      enableSorting: false,
      cell: ({ row }) =>
        isUndoable(row.original) ? (
          <AllocationActionsMenu allocation={row.original} onUndo={onUndo} />
        ) : (
          <span className="text-ink-faint" aria-label="Sin acciones disponibles">
            —
          </span>
        ),
      meta: { align: 'right', headerClassName: 'w-14' },
    },
  ];
}

export function StudentCreditAllocationsCard({ studentId }) {
  const { usuario } = useAuth();
  const isDirector = usuario?.roles?.includes('DIRECTOR') ?? false;
  const { data, isLoading, isError, refetch } = useStudentCreditAllocations(studentId);
  const [selectedAllocationId, setSelectedAllocationId] = useState(null);
  const selectedAllocation = data?.find((allocation) => allocation.allocationId === selectedAllocationId);

  return (
    <section aria-labelledby="student-credit-allocations-heading">
      <Card className="overflow-hidden">
        <div className="flex items-center gap-1.5 px-5 pt-5 pb-3">
          <h2 id="student-credit-allocations-heading" className="font-heading text-base font-semibold text-ink">
            Imputaciones de saldo a favor
          </h2>
          <InfoTip label="Qué es una imputación">
            Cada fila es una parte del saldo a favor aplicada a una factura. Deshacerla reabre la factura y devuelve el importe al saldo a favor sin imputar.
          </InfoTip>
        </div>
        <DataTable
          columns={buildColumns({ isDirector, onUndo: (allocation) => setSelectedAllocationId(allocation.allocationId) })}
          data={data}
          getRowId={(allocation) => String(allocation.allocationId)}
          isLoading={isLoading}
          isError={isError}
          onRetry={refetch}
          errorMessage="No pudimos cargar las imputaciones."
          initialSorting={[{ id: 'allocatedOn', desc: true }]}
          minWidth={560}
          emptyState={
            <EmptyState
              icon={<Layers className="mx-auto size-6 text-ink-faint" />}
              title="Todavía no hay imputaciones de saldo a favor"
              description="Cuando el saldo a favor del alumno se aplique a una factura, vas a verlo acá y vas a poder deshacerlo si fue un error."
            />
          }
        />
      </Card>
      {selectedAllocation && (
        <UndoAllocationDialog
          key={selectedAllocation.allocationId}
          allocation={selectedAllocation}
          studentId={studentId}
          onClose={() => setSelectedAllocationId(null)}
          onRefresh={refetch}
        />
      )}
    </section>
  );
}
