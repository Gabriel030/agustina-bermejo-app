import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Skeleton } from '@/components/Skeleton';

export function StudentSearchCombobox({ id, value, onValueChange, open, loading, students, onSelect }) {
  const listboxId = `${id}-results`;
  return (
    <div className="relative">
      <Input
        id={id}
        role="combobox"
        type="text"
        autoComplete="off"
        placeholder="Apellido o DNI"
        value={value}
        onChange={(event) => onValueChange(event.target.value)}
        aria-autocomplete="list"
        aria-expanded={open}
        aria-controls={open ? listboxId : undefined}
        className="min-h-11 md:min-h-9"
      />
      {open && (
        <div
          id={listboxId}
          className="absolute inset-x-0 top-full z-10 mt-1 flex flex-col gap-1 rounded-card border border-border bg-surface p-1 shadow-card"
        >
          {loading && <Skeleton className="h-11 w-full rounded-control" />}
          {!loading && students.length === 0 && <p className="px-3 py-3 text-sm text-ink-soft">Sin resultados</p>}
          {!loading && students.length > 0 && (
            <div role="listbox" aria-label="Alumnos encontrados" className="flex flex-col gap-1">
              {students.map((student) => (
                <Button
                  key={student.id}
                  type="button"
                  variant="ghost"
                  role="option"
                  aria-selected="false"
                  onClick={() => onSelect(student)}
                  className="flex h-auto min-h-11 w-full flex-col items-start justify-center gap-0.5 whitespace-normal rounded-control px-3 py-2 text-left font-normal"
                >
                  <span className="font-medium text-ink">{`${student.apellido}, ${student.nombre}`}</span>
                  <span className="text-xs text-ink-faint">{`DNI ${student.dni}`}</span>
                </Button>
              ))}
            </div>
          )}
        </div>
      )}
    </div>
  );
}
