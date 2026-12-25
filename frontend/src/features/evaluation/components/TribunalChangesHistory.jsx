import { ChevronRight } from 'lucide-react';
import { Collapsible, CollapsibleContent, CollapsibleTrigger } from '@/components/ui/collapsible';
import { Skeleton } from '@/components/Skeleton';
import { formatearFecha } from '@/lib/comisiones';
import { useTribunalChanges } from '../hooks/useExamBoardTribunal';
import { TRIBUNAL_CHANGE_LABEL } from '../lib/examBoardTribunal';

function changeDescription(change) {
  const replaced = change.previousInstructorName ? ` · reemplaza a ${change.previousInstructorName}` : '';
  return `${change.instructorName}${replaced}`;
}

export function TribunalChangesHistory({ boardId }) {
  const query = useTribunalChanges(boardId);
  const changes = query.data ?? [];

  return (
    <Collapsible className="group/history">
      <CollapsibleTrigger className="flex min-h-11 w-full items-center gap-2 text-left text-size-12 font-bold uppercase tracking-wide text-ink-soft md:min-h-8">
        <span className="flex-1">{`Cambios del tribunal${query.data ? ` (${changes.length})` : ''}`}</span>
        <ChevronRight aria-hidden="true" className="size-4 transition-transform group-data-[state=open]/history:rotate-90" />
      </CollapsibleTrigger>
      <CollapsibleContent>
        {query.isPending && <Skeleton className="h-10" />}
        {query.isError && <p className="text-size-13 text-danger">No pudimos cargar los cambios del tribunal.</p>}
        {query.data && changes.length === 0 && <p className="text-size-13 text-ink-faint">Todavía no hubo cambios en el tribunal.</p>}
        {changes.length > 0 && (
          <ul className="flex flex-col divide-y divide-border">
            {changes.map((change) => (
              <li key={change.id} className="flex flex-col gap-0.5 py-2 text-size-13 sm:flex-row sm:gap-3">
                <time dateTime={change.occurredAt} className="min-w-28 text-size-12-5 text-ink-faint">
                  {formatearFecha(change.occurredAt)}
                </time>
                <span className="text-ink">
                  <b>{TRIBUNAL_CHANGE_LABEL[change.type] ?? change.type}</b> · {changeDescription(change)}
                  {change.actorName && <span className="text-ink-soft"> · {change.actorName}</span>}
                </span>
              </li>
            ))}
          </ul>
        )}
      </CollapsibleContent>
    </Collapsible>
  );
}
