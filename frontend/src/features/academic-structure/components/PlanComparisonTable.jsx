import { differenceOf } from '@/features/academic-structure/lib/planMappingGrid';
import { cn } from '@/lib/utils';


function formatValue(value) {
  return value === null || value === undefined ? '—' : String(value);
}

function formatDifference(difference) {
  if (difference === null) return '—';
  if (difference === 0) return 'Sin cambio';
  return difference > 0 ? `+${difference}` : String(difference);
}

export function PlanComparisonTable({ rows, todayLabel = 'Hoy', nextLabel = 'Nuevo', caption }) {
  return (
    <div role="table" aria-label={caption} className="flex flex-col overflow-hidden rounded-control border border-border">
      <div role="row" className="grid grid-cols-[1.6fr_1fr_1fr_1fr] gap-3 bg-neutral-bg px-4 py-2 text-size-12 font-medium uppercase tracking-wide text-ink-faint">
        <span role="columnheader">Campo</span>
        <span role="columnheader">{todayLabel}</span>
        <span role="columnheader" className="text-ink">{nextLabel}</span>
        <span role="columnheader">Diferencia</span>
      </div>
      {rows.map((row) => {
        const difference = differenceOf(row.today, row.next);
        return (
          <div key={row.field} role="row" className="grid grid-cols-[1.6fr_1fr_1fr_1fr] items-center gap-3 border-t border-border px-4 py-3">
            <span role="cell" className="text-size-14 text-ink">{row.field}</span>
            <span role="cell" className="text-size-14 tabular-nums text-ink-soft">{formatValue(row.today)}</span>
            <span role="cell" className="bg-accent-soft text-size-14 font-medium tabular-nums text-ink">{formatValue(row.next)}</span>
            <span role="cell" className={cn('text-size-14 tabular-nums', difference ? 'text-ink' : 'text-ink-faint')}>{formatDifference(difference)}</span>
          </div>
        );
      })}
    </div>
  );
}
