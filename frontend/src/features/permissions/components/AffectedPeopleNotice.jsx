import { ChevronRight, Users } from 'lucide-react';
import { Collapsible, CollapsibleContent, CollapsibleTrigger } from '@/components/ui/collapsible';
import { roleLabel } from '@/features/permissions/lib/permissionGrid';
import { staffFullName } from '@/features/permissions/lib/roleChange';

export function AffectedPeopleNotice({ roleId, people, notes = [] }) {
  const count = people.length;
  const roleName = roleLabel(roleId);
  const headline = count === 1 ? `Este cambio afecta a la persona con rol ${roleName}` : `Este cambio afecta a las ${count} personas con rol ${roleName}`;
  return (
    <section aria-label={`Personas afectadas: ${roleName}`} className="flex flex-col gap-2 rounded-control bg-accent-soft px-3.5 py-3 text-size-13 text-ink">
      <p className="flex items-center gap-2 font-semibold">
        <Users className="size-4 shrink-0 text-primary" aria-hidden="true" />
        {headline}
      </p>
      {notes.length > 0 && (
        <ul className="flex flex-col gap-0.5 text-size-12 text-ink-soft">
          {notes.map((entry) => (
            <li key={entry.mode}>
              {entry.modules.join(', ')}: {entry.note}
            </li>
          ))}
        </ul>
      )}
      {count > 0 && (
        <Collapsible>
          <CollapsibleTrigger className="group flex min-h-11 items-center gap-1.5 text-size-13 font-semibold text-primary md:min-h-8">
            <ChevronRight className="size-4 transition-transform group-data-[state=open]:rotate-90 motion-reduce:transition-none" aria-hidden="true" />
            Ver quiénes son
          </CollapsibleTrigger>
          <CollapsibleContent>
            <ul className="mt-1 flex flex-col gap-1 pl-5 text-size-13 text-ink-soft">
              {people.map((person) => (
                <li key={person.id}>{staffFullName(person)}</li>
              ))}
            </ul>
          </CollapsibleContent>
        </Collapsible>
      )}
    </section>
  );
}
