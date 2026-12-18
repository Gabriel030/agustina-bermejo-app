import { useState } from 'react';
import { Input } from '@/components/ui/input';
import { Skeleton } from '@/components/Skeleton';
import { cn } from '@/lib/utils';

export function StudentSearchCombobox({ id, value, onValueChange, open, loading, students, onSelect }) {
  const listboxId = `${id}-results`;
  const [activeIndex, setActiveIndex] = useState(-1);
  const [dismissed, setDismissed] = useState(false);
  const expanded = open && !dismissed;
  const hasOptions = expanded && !loading && students.length > 0;
  const activeId = hasOptions && activeIndex >= 0 ? `${listboxId}-${students[activeIndex].id}` : undefined;

  function handleChange(nextValue) {
    setDismissed(false);
    setActiveIndex(-1);
    onValueChange(nextValue);
  }

  function handleSelect(student) {
    setActiveIndex(-1);
    onSelect(student);
  }

  function handleKeyDown(event) {
    if (event.key === 'Escape') {
      setDismissed(true);
      setActiveIndex(-1);
      return;
    }
    if (!hasOptions) return;
    if (event.key === 'ArrowDown') {
      event.preventDefault();
      setActiveIndex((index) => (index + 1) % students.length);
    } else if (event.key === 'ArrowUp') {
      event.preventDefault();
      setActiveIndex((index) => (index <= 0 ? students.length - 1 : index - 1));
    } else if (event.key === 'Enter' && activeIndex >= 0) {
      event.preventDefault();
      handleSelect(students[activeIndex]);
    }
  }

  let announcement = '';
  if (expanded && !loading) {
    announcement = students.length === 0 ? 'Sin resultados para esa búsqueda.' : `${students.length} alumnos encontrados`;
  }

  return (
    <div className="relative">
      <Input
        id={id}
        role="combobox"
        type="text"
        autoComplete="off"
        placeholder="Apellido, nombre o DNI"
        value={value}
        onChange={(event) => handleChange(event.target.value)}
        onKeyDown={handleKeyDown}
        aria-autocomplete="list"
        aria-haspopup="listbox"
        aria-expanded={hasOptions}
        aria-controls={hasOptions ? listboxId : undefined}
        aria-activedescendant={activeId}
        className="min-h-11 md:min-h-9"
      />
      <p role="status" className="sr-only">
        {announcement}
      </p>
      {expanded && (
        <div className="absolute inset-x-0 top-full z-10 mt-1 flex flex-col gap-1 rounded-card border border-border bg-surface p-1 shadow-card">
          {loading && <Skeleton className="h-11 w-full rounded-control" />}
          {!loading && students.length === 0 && <p className="px-3 py-3 text-sm text-ink-soft">Sin resultados para esa búsqueda.</p>}
          {hasOptions && (
            <div id={listboxId} role="listbox" aria-label="Alumnos encontrados" className="flex flex-col gap-1">
              {students.map((student, index) => (
                <div
                  key={student.id}
                  id={`${listboxId}-${student.id}`}
                  role="option"
                  aria-selected={index === activeIndex}
                  tabIndex={-1}
                  onMouseDown={(event) => event.preventDefault()}
                  onClick={() => handleSelect(student)}
                  className={cn(
                    'flex min-h-11 w-full cursor-pointer flex-col items-start justify-center gap-0.5 rounded-control px-3 py-2 text-left hover:bg-neutral-bg',
                    index === activeIndex && 'bg-neutral-bg',
                  )}
                >
                  <span className="font-medium text-ink">{`${student.apellido}, ${student.nombre}`}</span>
                  <span className="text-xs text-ink-faint">{`DNI ${student.dni}`}</span>
                </div>
              ))}
            </div>
          )}
        </div>
      )}
    </div>
  );
}
