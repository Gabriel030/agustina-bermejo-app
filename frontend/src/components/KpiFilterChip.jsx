import { cva } from 'class-variance-authority';
import { cn } from '@/lib/utils';

const chip = cva(
  'flex min-h-11 gap-2 text-left transition-colors duration-(--dur-fast) ease-(--ease-out) focus-visible:ring-0 focus-visible:outline-2 focus-visible:outline-solid focus-visible:outline-offset-2 focus-visible:outline-(--focus-ring)',
  {
    variants: {
      variant: {
        card: 'items-baseline rounded-card border border-border bg-surface px-3.5 py-2 hover:bg-neutral-bg',
        inline: 'items-baseline rounded-control border border-transparent px-3 py-1.5 hover:bg-neutral-bg/60',
        segmented: 'relative z-10 items-center gap-2 rounded-(--r-seg-indicator) px-3 font-semibold duration-(--dur-base) max-sm:justify-between',
      },
      pressed: { true: '', false: '' },
    },
    compoundVariants: [
      { variant: 'card', pressed: true, className: 'border-primary bg-accent-soft ring-1 ring-primary hover:bg-accent-soft' },
      { variant: 'inline', pressed: true, className: 'border-border bg-surface ring-2 ring-primary' },
      { variant: 'segmented', pressed: true, className: 'text-(--seg-active-fg)' },
      { variant: 'segmented', pressed: false, className: 'text-ink-soft hover:bg-(--row-hover)' },
    ],
    defaultVariants: { variant: 'card', pressed: false },
  },
);

const COUNT = {
  card: 'text-size-22 leading-tight font-bold tabular-nums text-ink',
  inline: 'font-heading text-xl font-bold tabular-nums text-ink',
  segmented: '',
};

export function KpiFilterChip({ label, count, pressed, onClick, variant = 'card', ariaLabel, tone, className }) {
  const isCard = variant === 'card';
  const isSegmented = variant === 'segmented';
  const countClass = cn(COUNT[variant], tone === 'danger' && !pressed && 'text-danger');
  return (
    <button
      type="button"
      aria-pressed={pressed}
      aria-label={ariaLabel}
      data-state={isSegmented ? (pressed ? 'on' : 'off') : undefined}
      onClick={onClick}
      className={cn(chip({ variant, pressed: !!pressed }), className)}
    >
      {isCard ? <b className={countClass}>{count}</b> : null}
      {isCard && ' '}
      <span className={cn(isSegmented ? 'whitespace-nowrap text-size-13' : 'text-sm text-ink-soft', isCard && pressed && 'font-semibold text-primary')}>{label}</span>
      {isSegmented && ' '}
      {isSegmented && count !== undefined && (
        <b
          data-slot="segment-count"
          className={cn(
            'inline-flex h-5.5 min-w-5.5 items-center justify-center rounded-full px-1.5 text-size-12 leading-none font-bold tabular-nums',
            pressed ? 'bg-on-accent/20 text-(--seg-active-fg)' : 'bg-surface text-ink',
            tone === 'danger' && !pressed && 'text-danger',
          )}
        >
          {count}
        </b>
      )}
      {!isCard && !isSegmented && <span className={countClass}>{count}</span>}
    </button>
  );
}
