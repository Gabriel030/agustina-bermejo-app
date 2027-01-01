import { useState } from 'react';
import { Command as CommandPrimitive } from 'cmdk';
import { useNavigate } from 'react-router-dom';
import { ChevronRight, Loader2, SearchIcon, X } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { CommandGroup, CommandItem, CommandList } from '@/components/ui/command';
import { StatusPill } from '@/components/StatusPill';
import { Skeleton } from '@/components/Skeleton';
import { useDebouncedValue } from '@/hooks/useDebouncedValue';
import { cn } from '@/lib/utils';
import { useRoleCatalog } from '@/hooks/useRoleCatalog';
import { MIN_QUERY_LENGTH, usePeopleSearch } from '../hooks/usePeopleSearch';
import {
  countLabel,
  fullName,
  initialsOf,
  studentIdentifiers,
  totalResults,
  visibleChips,
} from '../lib/peopleSearch';

const DEBOUNCE_MS = 250;
const ALL_STUDENTS_VALUE = 'all-students';

function Avatar({ person }) {
  return (
    <span
      aria-hidden="true"
      className="flex size-9 shrink-0 items-center justify-center rounded-full bg-accent-soft font-heading text-size-13 font-bold text-accent-ink"
    >
      {initialsOf(person)}
    </span>
  );
}

function PersonRow({ person, secondary, chips, dualType, children }) {
  return (
    <>
      <Avatar person={person} />
      <span className="flex min-w-0 flex-1 flex-col gap-0.5">
        <span className="flex flex-wrap items-center gap-2">
          <span className="text-size-14 font-semibold text-ink">{fullName(person)}</span>
          {dualType && (
            <StatusPill tone="neutral" icon={null}>
              {dualType}
            </StatusPill>
          )}
          {children}
        </span>
        <span className="text-size-13 text-ink-faint">{secondary}</span>
        {chips}
      </span>
      <ChevronRight aria-hidden="true" className="hidden size-4 text-ink-faint group-data-[selected=true]/row:block" />
    </>
  );
}

function StudentChips({ student }) {
  if (student.enrollments.length === 0) {
    return <span className="text-size-13 text-ink-faint">Sin inscripciones</span>;
  }
  const { shown, hidden } = visibleChips(student.enrollments, student.withdrawn);
  return (
    <span className="flex flex-wrap gap-1.5">
      {shown.map((chip) => (
        <StatusPill key={chip.label} tone={chip.tone} icon={null}>
          {chip.label}
        </StatusPill>
      ))}
      {hidden > 0 && <StatusPill tone="neutral" icon={null}>{`+${hidden}`}</StatusPill>}
    </span>
  );
}

const ITEM_CLASS =
  'group/row min-h-14 gap-3 rounded-control px-2.5 py-2.5 relative before:absolute before:inset-y-2 before:left-0 before:w-[3px] before:rounded-full data-[selected=true]:before:bg-(--accent)';

function Results({ data, dualPeople, onOpen, onSeeAll }) {
  const { labelOf } = useRoleCatalog();
  const groups = [
    { key: 'students', heading: 'Alumnos', group: data.students },
    { key: 'prospects', heading: 'Postulantes', group: data.prospects },
    { key: 'staff', heading: 'Personal', group: data.staff },
  ].filter((entry) => entry.group && entry.group.items.length > 0);
  const grouped = groups.length > 1;

  return groups.map(({ key, heading, group }) => (
    <CommandGroup key={key} heading={grouped ? heading : undefined}>
      {group.items.map((person) => {
        if (key === 'students') {
          return (
            <CommandItem key={`student-${person.id}`} value={`student-${person.id}`} className={ITEM_CLASS} onSelect={() => onOpen('alumnos', person.id)}>
              <PersonRow person={person} secondary={studentIdentifiers(person)} chips={<StudentChips student={person} />} dualType={dualPeople.has(`student-${person.id}`) ? 'Alumno' : null}>
                {person.withdrawn && <StatusPill tone="neutral" icon={null}>Baja</StatusPill>}
              </PersonRow>
            </CommandItem>
          );
        }
        if (key === 'prospects') {
          return (
            <CommandItem key={`prospect-${person.id}`} value={`prospect-${person.id}`} className={ITEM_CLASS} onSelect={() => onOpen('alumnos', person.id)}>
              <PersonRow person={person} secondary={person.email} />
            </CommandItem>
          );
        }
        return (
          <CommandItem key={`staff-${person.id}`} value={`staff-${person.id}`} className={ITEM_CLASS} onSelect={() => onOpen('personal', person.id)}>
            <PersonRow person={person} secondary={person.roles.map(labelOf).join(', ')} dualType={dualPeople.has(`staff-${person.id}`) ? 'Personal' : null} />
          </CommandItem>
        );
      })}
      {key === 'students' && group.total > group.items.length && (
        <CommandItem value={ALL_STUDENTS_VALUE} className="min-h-11 rounded-control px-2.5 font-semibold text-accent-ink underline" onSelect={onSeeAll}>
          {`Ver los ${group.total} alumnos`}
        </CommandItem>
      )}
    </CommandGroup>
  ));
}

function dualPersonKeys(data) {
  const keys = new Set();
  if (!data?.students || !data?.staff) return keys;
  for (const student of data.students.items) {
    const match = data.staff.items.find((staff) => staff.firstName === student.firstName && staff.lastName === student.lastName);
    if (match) {
      keys.add(`student-${student.id}`);
      keys.add(`staff-${match.id}`);
    }
  }
  return keys;
}

function StatusBlock({ title, description, role = 'status', children }) {
  return (
    <div role={role} className="flex flex-col items-start gap-3 px-3.5 py-4">
      <div>
        <div className="text-size-14 font-semibold text-ink">{title}</div>
        {description && <div className="mt-1 text-size-13 text-ink-faint">{description}</div>}
      </div>
      {children}
    </div>
  );
}

function LoadingRows() {
  return (
    <div role="status" className="px-3 py-3">
      <div className="pb-2 text-size-13 text-ink-faint">Buscando…</div>
      {[0, 1, 2].map((row) => (
        <div key={row} className="flex gap-3 py-2">
          <Skeleton className="size-9 rounded-full" />
          <div className="flex flex-1 flex-col gap-2">
            <Skeleton className="h-3 w-1/2" />
            <Skeleton className="h-2.5 w-3/4" />
          </div>
        </div>
      ))}
    </div>
  );
}

export function PeopleSearchPanel({ onClose, screen = false, closeButton = null }) {
  const navigate = useNavigate();
  const [term, setTerm] = useState('');
  const debounced = useDebouncedValue(term, DEBOUNCE_MS);
  const trimmed = term.trim();
  const tooShort = trimmed.length < MIN_QUERY_LENGTH;
  const settled = trimmed === debounced.trim();
  const query = usePeopleSearch(debounced);
  const waiting = !tooShort && (!settled || query.isLoading);
  const data = !tooShort && settled ? query.data : undefined;
  const hasError = !tooShort && settled && query.isError && !query.isFetching;
  const count = totalResults(data);
  const dualPeople = dualPersonKeys(data);

  const open = (section, id) => {
    onClose();
    navigate(`/${section}/${id}`);
  };
  const seeAll = () => {
    onClose();
    navigate('/alumnos', { state: { search: trimmed } });
  };

  return (
    <CommandPrimitive shouldFilter={false} loop label="Buscar persona" className={cn('flex flex-col bg-transparent', screen && 'h-full')}>
      <div className="flex min-h-12 items-center gap-2 border-b border-border px-3">
        {closeButton}
        {!closeButton && <SearchIcon aria-hidden="true" className="size-[18px] shrink-0 text-ink-faint" />}
        <CommandPrimitive.Input
          value={term}
          onValueChange={setTerm}
          aria-label="Buscar persona"
          placeholder="Nombre, apellido, DNI o legajo"
          className="h-11 min-w-0 flex-1 bg-transparent rounded-control text-size-15 text-ink focus-visible:outline-2 focus-visible:outline-(--focus-ring) placeholder:text-ink-faint"
        />
        {waiting && <Loader2 aria-hidden="true" className="size-[18px] shrink-0 animate-spin text-accent-ink motion-reduce:animate-none" />}
        {term && (
          <Button type="button" variant="ghost" size="icon" aria-label="Borrar texto" className="size-11 shrink-0 text-ink-faint" onClick={() => setTerm('')}>
            <X aria-hidden="true" className="size-4" />
          </Button>
        )}
      </div>

      {tooShort && <StatusBlock title="Nombre, apellido, DNI o legajo" description="Escribí al menos 2 caracteres." />}
      {waiting && !hasError && <LoadingRows />}
      {hasError && (
        <StatusBlock role="alert" title="No pudimos completar la búsqueda. Intentá de nuevo.">
          <Button type="button" variant="outline" className="min-h-11" onClick={() => query.refetch()}>
            Reintentar
          </Button>
        </StatusBlock>
      )}
      {data && count === 0 && <StatusBlock title="No encontramos a nadie con ese dato" description="Probá con el apellido, el DNI o el legajo." />}
      {data && count > 0 && (
        <>
          <div role="status" className="sr-only">{countLabel(count)}. Usá las flechas para recorrerlos.</div>
          <CommandList className={cn('max-h-none p-1.5', !screen && 'max-h-[420px]')}>
            <Results data={data} dualPeople={dualPeople} onOpen={open} onSeeAll={seeAll} />
          </CommandList>
          {!screen && <div className="border-t border-border px-3 py-2 text-right text-size-12 text-ink-faint">↑ ↓ moverse · Enter abrir · Esc cerrar</div>}
        </>
      )}
    </CommandPrimitive>
  );
}
