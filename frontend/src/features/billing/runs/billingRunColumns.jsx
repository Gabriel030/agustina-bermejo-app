import { StatusPill } from '@/components/StatusPill';
import { formatDecimal } from '@/lib/formatNumber';
import { RUN_STATUS_LABELS, RUN_STATUS_TONES, TRIGGER_LABELS, formatRunDuration, formatRunStart, summarizeRun } from './nightlyRunLabels';

function processedLabel(run) {
  const summary = summarizeRun(run);
  if (run.status !== 'RUNNING') return formatDecimal(summary.processed);
  return `${formatDecimal(summary.processed)} de ${formatDecimal(summary.candidates)}`;
}

export const BILLING_RUN_COLUMNS = [
  {
    id: 'number',
    header: 'Corrida n.°',
    accessorFn: (run) => String(run.id),
    cell: ({ row }) => <span className="font-semibold text-ink">Corrida n.° {row.original.id}</span>,
    meta: { cardTitle: true, filterable: true, filterType: 'text', filterTitle: 'corrida' },
  },
  {
    id: 'trigger',
    header: 'Tipo',
    accessorFn: (run) => run.trigger,
    cell: ({ row }) => <StatusPill tone="neutral">{TRIGGER_LABELS[row.original.trigger] ?? row.original.trigger}</StatusPill>,
    meta: { filterable: true, filterTitle: 'tipo', filterLabel: (trigger) => TRIGGER_LABELS[trigger] ?? trigger },
  },
  {
    id: 'startedAt',
    header: 'Fecha',
    accessorFn: (run) => run.businessDate,
    cell: ({ row }) => <span className="tabular-nums">{formatRunStart(row.original)}</span>,
    meta: { filterable: true, filterType: 'range', rangeKind: 'date', filterTitle: 'fecha' },
  },
  {
    id: 'duration',
    header: 'Duración',
    accessorFn: (run) => run.durationSeconds ?? 0,
    cell: ({ row }) => <span className="tabular-nums text-ink-soft">{formatRunDuration(row.original.durationSeconds)}</span>,
    meta: { filterable: true, filterType: 'range', rangeKind: 'amount', filterTitle: 'duración' },
  },
  {
    id: 'processed',
    header: 'Procesados',
    accessorFn: (run) => summarizeRun(run).processed,
    cell: ({ row }) => <span className="tabular-nums">{processedLabel(row.original)}</span>,
    meta: { filterable: true, filterType: 'range', rangeKind: 'amount', filterTitle: 'procesados' },
  },
  {
    id: 'withErrors',
    header: 'Con errores',
    accessorFn: (run) => summarizeRun(run).failed,
    cell: ({ row }) => {
      const failed = summarizeRun(row.original).failed;
      return <span className={failed > 0 ? 'font-bold tabular-nums text-danger' : 'tabular-nums text-ink-faint'}>{formatDecimal(failed)}</span>;
    },
    meta: { filterable: true, filterType: 'range', rangeKind: 'amount', filterTitle: 'con errores' },
  },
  {
    id: 'status',
    header: 'Estado',
    accessorFn: (run) => run.status,
    cell: ({ row }) => (
      <StatusPill tone={RUN_STATUS_TONES[row.original.status] ?? 'neutral'}>{RUN_STATUS_LABELS[row.original.status] ?? row.original.status}</StatusPill>
    ),
    meta: { filterable: true, filterTitle: 'estado', filterLabel: (status) => RUN_STATUS_LABELS[status] ?? status },
  },
];
