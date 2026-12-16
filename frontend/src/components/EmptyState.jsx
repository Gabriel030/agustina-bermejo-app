import { isValidElement } from 'react';
import { Inbox, Lock, SearchX, TriangleAlert } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { cn } from '@/lib/utils';

const VARIANTS = {
  initial: { Icon: Inbox, tile: 'bg-accent-soft text-accent-ink' },
  filtered: { Icon: SearchX, tile: 'bg-neutral-bg text-ink-soft' },
  forbidden: { Icon: Lock, tile: 'bg-warning-bg text-ink' },
  error: { Icon: TriangleAlert, tile: 'bg-danger-bg text-ink' },
};

export function EmptyState({ variant = 'initial', icon, title, description, action, onClearFilters, className }) {
  const { Icon: DefaultIcon, tile } = VARIANTS[variant] ?? VARIANTS.initial;
  const Icon = icon ?? DefaultIcon;
  const resolvedAction =
    action ??
    (variant === 'filtered' && onClearFilters ? (
      <Button type="button" variant="outline" onClick={onClearFilters}>
        Limpiar filtros
      </Button>
    ) : null);
  return (
    <div
      data-variant={variant}
      className={cn('flex flex-col items-center justify-center gap-2 px-6 py-8 text-center', className)}
    >
      <div
        data-testid="empty-state-tile"
        className={cn('mb-1 flex size-12 items-center justify-center rounded-card', tile)}
      >
        {typeof Icon === 'string' ? (
          <span aria-hidden="true" className="text-2xl leading-none">
            {Icon}
          </span>
        ) : isValidElement(Icon) ? (
          Icon
        ) : (
          <Icon aria-hidden="true" className="size-6" />
        )}
      </div>
      <div className="font-heading text-size-16 font-semibold text-ink">{title}</div>
      {description && <div className="max-w-95 text-size-13-5 text-ink-faint">{description}</div>}
      {resolvedAction && <div className="mt-2">{resolvedAction}</div>}
    </div>
  );
}
