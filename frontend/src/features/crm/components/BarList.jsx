import { Link } from 'react-router-dom';
import { cn } from '@/lib/utils';

const TONE_CLASS = {
  accent: 'bg-primary',
  danger: 'bg-danger',
  success: 'bg-success',
};

export const BAR_ROW_HEIGHT = 36;

export function BarList({ items, tone = 'accent' }) {
  const max = Math.max(1, ...items.map((item) => item.value));
  return (
    <ul className="flex h-full flex-col justify-around gap-1">
      {items.map((item) => (
        <li key={item.key} className="grid grid-cols-[minmax(0,9rem)_1fr_auto] items-center gap-3 text-size-13">
          {item.to ? (
            <Link to={item.to} className="truncate text-ink underline-offset-2 hover:underline">{item.label}</Link>
          ) : (
            <span className="truncate text-ink">{item.label}</span>
          )}
          <span aria-hidden="true" className="h-3 overflow-hidden rounded-full bg-neutral-bg">
            <span className={cn('block h-full rounded-full', TONE_CLASS[tone])} style={{ width: `${(item.value / max) * 100}%` }} />
          </span>
          <span className="min-w-8 text-right font-semibold tabular-nums text-ink">{item.value}</span>
        </li>
      ))}
    </ul>
  );
}
