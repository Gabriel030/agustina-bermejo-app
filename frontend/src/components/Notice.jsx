import { cn } from '@/lib/utils';

const TONES = {
  neutral: 'bg-neutral-bg text-ink-soft',
  accent: 'bg-accent-soft text-ink',
  warning: 'bg-warning-bg text-ink',
  success: 'bg-success-bg text-ink',
  danger: 'bg-danger-bg text-ink',
};

const BORDERS = {
  neutral: 'border border-border',
  accent: 'border border-primary/30',
  warning: 'border border-warning/40',
  success: 'border border-success/40',
  danger: 'border border-danger/40',
};

const ICON_TONES = {
  neutral: 'text-ink-soft',
  accent: 'text-primary',
  warning: 'text-warning',
  success: 'text-success',
  danger: 'text-danger',
};

export function Notice({ tone = 'neutral', title, icon: Icon, children, className, role = 'note', ...props }) {
  if (!Icon) {
    return (
      <div role={role} {...props} className={cn('rounded-card px-3 py-2.5 text-size-12-5 leading-snug', TONES[tone], className)}>
        {title && <b className="font-bold">{title} </b>}
        {children}
      </div>
    );
  }
  return (
    <div
      role={role}
      {...props}
      className={cn('flex items-start gap-3 rounded-card px-4 py-3.5 text-size-13 leading-snug', TONES[tone], BORDERS[tone], className)}
    >
      <Icon className={cn('mt-0.5 size-4.5 shrink-0', ICON_TONES[tone])} aria-hidden="true" />
      <div className="flex min-w-0 flex-col gap-0.5">
        {title && <b className="font-bold">{title}</b>}
        {children}
      </div>
    </div>
  );
}
