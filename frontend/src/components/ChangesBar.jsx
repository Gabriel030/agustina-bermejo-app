import { Button } from '@/components/ui/button';
import { Card } from '@/components/Card';
import { InfoTip } from '@/components/InfoTip';
import { cn } from '@/lib/utils';

export const ARIA_DISABLED_CLASSES = 'aria-disabled:cursor-not-allowed aria-disabled:border-(--border) aria-disabled:bg-(--disabled-bg) aria-disabled:text-(--disabled-fg) aria-disabled:shadow-none';
const NO_CHANGES_TITLE = 'Sin cambios por aplicar';
const READ_ONLY_TITLE = 'Solo lectura';
const NO_CHANGES_HINT = 'Cambiá un valor para habilitar «Revisar cambios»';

function pendingTitle(changeCount) {
  return `${changeCount} ${changeCount === 1 ? 'cambio' : 'cambios'} por aplicar`;
}

function barHint({ readOnly, hasChanges, blockedReason }) {
  if (readOnly) return null;
  return hasChanges ? blockedReason : NO_CHANGES_HINT;
}

function barTitle({ readOnly, changeCount, savedDraftLabel }) {
  if (readOnly) return READ_ONLY_TITLE;
  if (changeCount > 0) return pendingTitle(changeCount);
  return savedDraftLabel ?? NO_CHANGES_TITLE;
}

export function ChangesBar({
  changeCount,
  savedDraftLabel,
  blockedReason,
  info,
  loading = false,
  readOnly = false,
  onDiscard,
  onReview,
  reviewLabel = 'Revisar cambios',
  className,
  'aria-label': ariaLabel = 'Cambios por aplicar',
}) {
  const hasLocalChanges = !readOnly && changeCount > 0;
  const hasChanges = hasLocalChanges || (!readOnly && Boolean(savedDraftLabel));
  const reviewBlocked = !hasChanges || Boolean(blockedReason);
  const hint = barHint({ readOnly, hasChanges, blockedReason });
  const title = barTitle({ readOnly, changeCount, savedDraftLabel });
  return (
    <Card role="region" aria-label={ariaLabel} className={cn('flex flex-wrap items-center gap-x-4 gap-y-3 px-4 py-3.5', className)}>
      <div className="min-w-44 flex-1">
        <b className="block text-size-14 text-ink" aria-live="polite">
          {title}
        </b>
        {hint && <small className={cn('block text-xs', blockedReason ? 'font-semibold text-danger' : 'text-ink-faint')}>{hint}</small>}
      </div>
      <div className="flex w-full items-center gap-2 md:w-auto">
        {info && <InfoTip label="Cómo se aplican los cambios">{info}</InfoTip>}
        <Button
          type="button"
          variant="outline"
          className={cn('min-h-11 max-md:flex-1', ARIA_DISABLED_CLASSES)}
          aria-disabled={!hasLocalChanges || undefined}
          onClick={hasLocalChanges ? onDiscard : undefined}
        >
          Descartar
        </Button>
        <Button
          type="button"
          variant="primary"
          className={cn('min-h-11 max-md:flex-[1.4]', ARIA_DISABLED_CLASSES)}
          loading={loading}
          aria-disabled={reviewBlocked || undefined}
          onClick={hasChanges ? onReview : undefined}
        >
          {reviewLabel}
        </Button>
      </div>
    </Card>
  );
}
