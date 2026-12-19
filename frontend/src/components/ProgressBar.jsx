import { formatChartValue } from '@/components/charts/chartFormat';
import { cn } from '@/lib/utils';

const TONE_CLASSES = {
  accent: 'bg-primary',
  success: 'bg-success',
  warning: 'bg-warning',
  danger: 'bg-danger',
};

export function ProgressBar({ value, label, ariaLabel, tone = 'accent', showValue = true, markerValue, className }) {
  const clamped = Math.min(100, Math.max(0, Number(value) || 0));
  const marker = markerValue == null ? null : Math.min(100, Math.max(0, Number(markerValue) || 0));
  const text = formatChartValue(clamped, { unit: 'percent' });

  return (
    <div className={cn('flex flex-col gap-1', className)}>
      {(label || showValue) && (
        <div className="flex items-center justify-between gap-2 text-xs">
          {label && <span className="text-ink-soft">{label}</span>}
          {showValue && <span className="ml-auto font-medium tabular-nums text-ink">{text}</span>}
        </div>
      )}
      <div
        role="progressbar"
        aria-label={ariaLabel ?? label ?? 'Progreso'}
        aria-valuemin={0}
        aria-valuemax={100}
        aria-valuenow={clamped}
        aria-valuetext={text}
        className="relative h-2 w-full overflow-hidden rounded-full bg-neutral-bg"
      >
        <div
          className={cn('h-full rounded-full transition-[width] duration-(--dur-slow) ease-(--ease-out)', TONE_CLASSES[tone] ?? TONE_CLASSES.accent)}
          style={{ width: `${clamped}%` }}
        />
        {marker != null && (
          <div data-testid="progress-marker" aria-hidden="true" className="absolute inset-y-0 w-0.5 bg-ink" style={{ left: `${marker}%` }} />
        )}
      </div>
    </div>
  );
}
