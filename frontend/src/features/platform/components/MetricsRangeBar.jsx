import { ChoiceChip } from '@/components/ChoiceChip';
import { METRIC_RANGES } from '@/features/platform/lib/metricsView';

export function MetricsRangeBar({ rangeId, onChange }) {
  return (
    <div role="group" aria-label="Rango de tiempo" className="flex flex-wrap gap-2">
      {METRIC_RANGES.map((range) => (
        <ChoiceChip key={range.id} size="md" selected={range.id === rangeId} onClick={() => onChange(range.id)} className="pointer-coarse:min-h-11">
          {range.label}
        </ChoiceChip>
      ))}
    </div>
  );
}
