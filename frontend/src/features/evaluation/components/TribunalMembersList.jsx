import { Button } from '@/components/ui/button';
import { DisabledReason } from '@/components/DisabledReason';

export function TribunalMembersList({ tribunal, canEdit, reason, onRemove, onReplace }) {
  if (!tribunal || tribunal.length === 0) {
    return <p className="text-size-13 text-ink-faint">Sin asignar</p>;
  }
  return (
    <ul className="flex flex-col gap-2">
      {tribunal.map((member) => (
        <li key={member.id} className="flex flex-wrap items-center justify-between gap-2 rounded-control border border-border px-3 py-2">
          <span className="text-size-14 text-ink">{member.name}</span>
          {canEdit && (
            <span className="flex gap-2">
              <DisabledReason reason={reason}>
                <Button variant="outline" size="sm" className="min-h-11 md:min-h-8" disabled={Boolean(reason)} aria-label={`Reemplazar a ${member.name}`} onClick={() => onReplace(member)}>
                  Reemplazar
                </Button>
              </DisabledReason>
              <DisabledReason reason={reason}>
                <Button variant="outline" size="sm" className="min-h-11 text-danger md:min-h-8" disabled={Boolean(reason)} aria-label={`Quitar a ${member.name}`} onClick={() => onRemove(member)}>
                  Quitar
                </Button>
              </DisabledReason>
            </span>
          )}
        </li>
      ))}
    </ul>
  );
}
