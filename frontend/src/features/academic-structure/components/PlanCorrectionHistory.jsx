import { Card } from '@/components/Card';
import { EmptyState } from '@/components/EmptyState';
import { DataTable } from '@/components/table/DataTable';
import { formatDate } from '@/lib/billing';
import { usePlanCorrectionHistory } from '@/features/academic-structure/hooks/usePlanCorrections';
import { correctionTypeLabel } from '@/features/academic-structure/lib/planCorrection';

function describeStudents(entry) {
  const parts = [];
  if (entry.canNowEnrollCount > 0) parts.push(`${entry.canNowEnrollCount} pasan a poder anotarse`);
  if (entry.nowFailingCount > 0) parts.push(`${entry.nowFailingCount} pasan a incumplir`);
  if (entry.graduationBrokenCount > 0) parts.push(`${entry.graduationBrokenCount} pierden el egreso pendiente`);
  return parts.length > 0 ? parts.join(', ') : 'Sin alumnos afectados';
}

const COLUMNS = [
  { id: 'date', header: 'Fecha', accessorFn: (entry) => entry.createdAt, cell: ({ row }) => formatDate(row.original.createdAt), meta: { cardTitle: true } },
  { id: 'actor', header: 'Quién', accessorKey: 'actorName', enableSorting: false },
  { id: 'type', header: 'Qué', accessorFn: (entry) => correctionTypeLabel(entry.type), enableSorting: false },
  { id: 'students', header: 'Alumnos', accessorFn: describeStudents, enableSorting: false },
  { id: 'reason', header: 'Motivo', accessorKey: 'reason', enableSorting: false },
];

export function PlanCorrectionHistory({ planId }) {
  const { data, isLoading, isError, refetch } = usePlanCorrectionHistory(planId);

  return (
    <Card className="p-4" aria-label="Historial de correcciones del plan">
      <h3 className="mb-3 text-size-12 font-bold uppercase tracking-widest text-ink-faint">Historial de correcciones</h3>
      <DataTable
        columns={COLUMNS}
        data={data ?? []}
        getRowId={(entry) => String(entry.id)}
        isLoading={isLoading}
        isError={isError}
        onRetry={refetch}
        errorMessage="No pudimos cargar el historial de correcciones."
        initialSorting={[{ id: 'date', desc: true }]}
        emptyState={
          <EmptyState
            title="Este plan no tiene correcciones"
            description="Las correcciones con alumnos matriculados quedan registradas acá."
          />
        }
        minWidth={640}
      />
    </Card>
  );
}
