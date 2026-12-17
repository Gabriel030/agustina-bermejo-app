import { AlertTriangle, CircleCheck, XCircle } from 'lucide-react';
import { cn } from '@/lib/utils';

const TONOS = {
  success: 'bg-tone-success-bg text-tone-success-fg',
  warning: 'bg-tone-warning-bg text-tone-warning-fg',
  danger: 'bg-tone-danger-bg text-tone-danger-fg',
  accent: 'bg-tone-accent-bg text-tone-accent-fg',
  neutral: 'bg-tone-neutral-bg text-tone-neutral-fg',
  highlight: 'bg-highlight-bg text-highlight-ink',
};

const COLOR_DOT = {
  success: 'bg-tone-success-mark',
  warning: 'bg-tone-warning-mark',
  danger: 'bg-tone-danger-mark',
  accent: 'bg-tone-accent-mark',
  neutral: 'bg-tone-neutral-mark',
  highlight: 'bg-highlight',
};

const ICONO_POR_TONO = {
  success: CircleCheck,
  warning: AlertTriangle,
  danger: XCircle,
};

export function StatusPill({ tone = 'neutral', dot = false, icon, className, children }) {
  const Icon = icon === undefined ? (dot ? null : ICONO_POR_TONO[tone]) : icon;
  return (
    <span
      data-slot="status-pill"
      data-tone={tone}
      className={cn(
        'inline-flex w-fit items-center gap-1.5 rounded-full px-3 py-1 text-size-12 font-bold',
        TONOS[tone],
        className,
      )}
    >
      {Icon && <Icon className="size-3.5 shrink-0" aria-hidden="true" />}
      {dot && <span className={cn('h-2 w-2 rounded-full', COLOR_DOT[tone])} />}
      {children}
    </span>
  );
}
