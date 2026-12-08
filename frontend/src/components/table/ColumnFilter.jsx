import { useState } from 'react';
import { ListFilter } from 'lucide-react';
import { Popover, PopoverContent, PopoverTrigger } from '@/components/ui/popover';
import { Checkbox } from '@/components/ui/checkbox';
import { Button } from '@/components/ui/button';
import { cn } from '@/lib/utils';

export function ColumnFilter({ label, options, selected, onChange, triggerLabel }) {
  const [open, setOpen] = useState(false);
  const allValues = options.map((option) => option.value);
  const effectiveSelected = selected ?? allValues;
  const isFiltering = selected != null && effectiveSelected.length < allValues.length;
  const allChecked = effectiveSelected.length === allValues.length;

  function commit(nextValues) {
    onChange(nextValues.length === allValues.length ? undefined : nextValues);
  }

  function toggleAll() {
    commit(allChecked ? [] : allValues);
  }

  function toggleOne(value) {
    const next = effectiveSelected.includes(value)
      ? effectiveSelected.filter((item) => item !== value)
      : [...effectiveSelected, value];
    commit(allValues.filter((item) => next.includes(item)));
  }

  return (
    <Popover open={open} onOpenChange={setOpen}>
      <PopoverTrigger asChild>
        {triggerLabel ? (
          <Button
            type="button"
            variant="outline"
            aria-label={`Filtrar por ${label}`}
            data-filtering={isFiltering}
            className={cn('min-h-11 gap-1.5 px-3 font-semibold text-ink-soft', isFiltering && 'border-primary bg-accent-soft text-primary')}
          >
            <ListFilter className="size-4" />
            {triggerLabel}
            {isFiltering && <span className="tabular-nums">({effectiveSelected.length})</span>}
          </Button>
        ) : (
          <button
            type="button"
            aria-label={`Filtrar por ${label}`}
            className={cn(
              'relative inline-flex size-6 items-center max-md:after:absolute max-md:after:-inset-2.5 justify-center rounded-control text-ink-faint transition-colors hover:bg-neutral-bg hover:text-ink focus-visible:ring-0 focus-visible:outline-2 focus-visible:outline-solid focus-visible:outline-offset-2 focus-visible:outline-(--focus-ring)',
              isFiltering && 'bg-accent-soft text-primary',
            )}
          >
            <ListFilter className="size-3.5" />
          </button>
        )}
      </PopoverTrigger>
      <PopoverContent align="start" className="w-56 gap-1 bg-dialog-bg p-2">
        <label className={cn('flex cursor-pointer items-center gap-2 rounded-control px-2 py-1.5 text-sm font-semibold text-ink hover:bg-neutral-bg', triggerLabel && 'min-h-11')}>
          <Checkbox checked={allChecked} onCheckedChange={toggleAll} />
          Seleccionar todo
        </label>
        <div className="flex max-h-60 flex-col overflow-y-auto border-t border-border pt-1">
          {options.map((option) => (
            <label
              key={String(option.value)}
              className={cn('flex cursor-pointer items-center gap-2 rounded-control px-2 py-1.5 text-sm text-ink hover:bg-neutral-bg', triggerLabel && 'min-h-11')}
            >
              <Checkbox checked={effectiveSelected.includes(option.value)} onCheckedChange={() => toggleOne(option.value)} />
              <span className="min-w-0 flex-1 truncate">{option.label}</span>
              {option.count != null && <span className="text-xs tabular-nums text-ink-faint">{option.count}</span>}
            </label>
          ))}
        </div>
        {isFiltering && (
          <Button type="button" variant="ghost" size="xs" className="self-start" onClick={() => onChange(undefined)}>
            Limpiar filtro
          </Button>
        )}
      </PopoverContent>
    </Popover>
  );
}
