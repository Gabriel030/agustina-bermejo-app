import { formatChartValue } from '@/components/charts';
import { cn } from '@/lib/utils';

const TONE_CLASS = {
  success: 'text-success-ink',
  warning: 'text-warning-ink',
  danger: 'text-danger-ink',
};

export function IndicatorTiles({ tiles, currency }) {
  return (
    <dl className="grid grid-cols-2 gap-3 sm:grid-cols-5">
      {tiles.map((tile) => (
        <div key={tile.key} className="flex min-w-0 flex-col gap-1 rounded-card border border-border bg-surface p-3">
          <dt className="text-size-11 font-bold uppercase tracking-wide text-ink-soft">{tile.label}</dt>
          <dd className={cn('font-heading text-size-page-title font-bold tabular-nums text-ink', TONE_CLASS[tile.tone])}>
            {formatChartValue(tile.value, { unit: tile.unit, currency })}
          </dd>
        </div>
      ))}
    </dl>
  );
}
