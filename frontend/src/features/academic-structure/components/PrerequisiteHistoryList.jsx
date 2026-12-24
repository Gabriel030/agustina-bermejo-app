import { useState } from 'react';
import { ChevronDown } from 'lucide-react';
import { Collapsible, CollapsibleContent, CollapsibleTrigger } from '@/components/ui/collapsible';
import { Skeleton } from '@/components/Skeleton';
import { LoadErrorState } from '@/components/LoadErrorState';
import { formatDate } from '@/lib/billing';
import { cn } from '@/lib/utils';

const ACTION_LABELS = { CREATED: 'Alta', REMOVED: 'Baja' };

export function PrerequisiteHistoryList({ historyQuery }) {
  const [open, setOpen] = useState(false);
  const { data, isLoading, isError, error, refetch } = historyQuery;
  const items = data?.items ?? [];
  const total = data?.totalElements ?? items.length;

  return (
    <Collapsible open={open} onOpenChange={setOpen} className="flex flex-col gap-2">
      <CollapsibleTrigger className="flex min-h-11 items-center justify-between gap-2 text-left text-size-13 font-bold text-ink">
        <span>{data ? `Historial (${total})` : 'Historial'}</span>
        <ChevronDown className={cn('size-4 text-ink-faint transition-transform', open && 'rotate-180')} aria-hidden="true" />
      </CollapsibleTrigger>
      <CollapsibleContent>
        {isLoading && <Skeleton className="h-16" />}
        {isError && <LoadErrorState error={error} onRetry={refetch} resource="el historial" bare />}
        {!isLoading && !isError && items.length === 0 && (
          <p className="text-size-13 text-ink-faint">Todavía no hay movimientos.</p>
        )}
        {!isLoading && !isError && items.length > 0 && (
          <ul className="flex flex-col divide-y divide-neutral-bg">
            {items.map((entry) => (
              <li key={entry.id} className="py-2 text-size-13 text-ink-soft">
                {formatDate(entry.occurredAt)} · <b className="font-semibold text-ink">{ACTION_LABELS[entry.action] ?? entry.action}</b>
                {' · '}
                {entry.prerequisiteSubjectName} · {entry.actorName}
              </li>
            ))}
          </ul>
        )}
      </CollapsibleContent>
    </Collapsible>
  );
}
