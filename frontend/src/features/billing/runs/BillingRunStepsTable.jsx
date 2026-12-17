import { useMemo } from 'react';
import { StatusPill } from '@/components/StatusPill';
import { DataTable } from '@/components/table/DataTable';
import { EmptyState } from '@/components/EmptyState';
import { useNightlyRunStepItems } from '@/features/billing/hooks/useNightlyRuns';
import { StepItemsTable } from './StepItemsTable';
import { STEP_STATUS_LABELS, STEP_STATUS_TONES, notApplicableReason, stepLabel } from './nightlyRunLabels';

function StepNote({ nightlyRunId, step }) {
  const items = useNightlyRunStepItems(nightlyRunId, step.step, { enabled: step.failed > 0 });
  if (step.status === 'NOT_APPLICABLE') return <span className="text-ink-soft">{notApplicableReason(step.notApplicableCode)}</span>;
  if (step.failed === 0) return null;
  const first = items.data?.find((item) => item.status === 'FAILED') ?? items.data?.[0];
  if (!first) return null;
  const others = (items.data?.length ?? 1) - 1;
  return (
    <span className="text-danger">
      {first.message}
      {others > 0 && <span className="text-ink-faint"> · y {others} más</span>}
    </span>
  );
}

function buildStepColumns(nightlyRunId) {
  return [
    {
      id: 'position',
      header: '#',
      enableSorting: false,
      accessorFn: (step) => step.position,
      cell: ({ row }) => <span className="tabular-nums text-ink-faint">{row.original.position}</span>,
      meta: { hideInCard: true },
    },
    {
      id: 'step',
      header: 'Paso',
      enableSorting: false,
      accessorFn: (step) => stepLabel(step.step),
      cell: ({ row }) => <span className="font-semibold text-ink">{stepLabel(row.original.step)}</span>,
      meta: { cardTitle: true },
    },
    {
      id: 'status',
      header: 'Estado',
      accessorFn: (step) => step.status,
      cell: ({ row }) => <StatusPill tone={STEP_STATUS_TONES[row.original.status] ?? 'neutral'}>{STEP_STATUS_LABELS[row.original.status] ?? row.original.status}</StatusPill>,
      meta: { filterable: true, filterTitle: 'estado', filterLabel: (status) => STEP_STATUS_LABELS[status] ?? status },
    },
    {
      id: 'processed',
      header: 'Procesados',
      accessorFn: (step) => step.processed,
      cell: ({ row }) => <span className="tabular-nums">{row.original.processed}</span>,
      meta: { filterable: true, filterType: 'range', rangeKind: 'amount', filterTitle: 'procesados' },
    },
    {
      id: 'skipped',
      header: 'Omitidos',
      accessorFn: (step) => step.skipped,
      cell: ({ row }) => <span className="tabular-nums">{row.original.skipped}</span>,
      meta: { filterable: true, filterType: 'range', rangeKind: 'amount', filterTitle: 'omitidos' },
    },
    {
      id: 'failed',
      header: 'Con error',
      accessorFn: (step) => step.failed,
      cell: ({ row }) => (
        <span className={row.original.failed > 0 ? 'font-bold tabular-nums text-danger' : 'tabular-nums text-ink-faint'}>{row.original.failed}</span>
      ),
      meta: { filterable: true, filterType: 'range', rangeKind: 'amount', filterTitle: 'con error' },
    },
    {
      id: 'detail',
      header: 'Detalle',
      enableSorting: false,
      accessorFn: (step) => step.notApplicableCode ?? '',
      cell: ({ row }) => <StepNote nightlyRunId={nightlyRunId} step={row.original} />,
    },
  ];
}

export function BillingRunStepsTable({ run }) {
  const steps = useMemo(() => run.steps.map((step, index) => ({ ...step, position: index + 1 })), [run.steps]);
  const columns = useMemo(() => buildStepColumns(run.id), [run.id]);

  return (
    <DataTable
      columns={columns}
      data={steps}
      getRowId={(step) => String(step.id)}
      renderExpanded={(row) => <StepItemsTable nightlyRunId={run.id} step={row.original.step} />}
      expandLabel="Ver omitidos y con error"
      emptyState={<EmptyState title="Esta corrida no registró pasos" />}
      minWidth={820}
    />
  );
}
