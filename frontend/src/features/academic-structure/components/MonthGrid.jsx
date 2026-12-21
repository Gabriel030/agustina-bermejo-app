import { Plus } from 'lucide-react';
import { MonthDayGrid } from '@/components/MonthDayGrid';
import { Button } from '@/components/ui/button';
import { cn } from '@/lib/utils';

export function MonthGrid({ year, month, entries, todayIso, selectedIso, onSelect, onNavigate, label }) {
  return (
    <MonthDayGrid
      year={year}
      month={month}
      selectedIso={selectedIso}
      onSelect={onSelect}
      onNavigate={onNavigate}
      label={label}
      emptyCellClassName="min-h-14 sm:min-h-20"
      renderDay={({ day, iso, dayIndex, selected, monthName, cellProps, choose }) => {
        const entry = entries[iso];
        const today = iso === todayIso;
        const weekend = dayIndex >= 5;
        return (
          <Button
            type="button"
            variant="ghost"
            size="inline"
            {...cellProps}
            aria-label={`${day} de ${monthName.toLowerCase()}${entry ? `: ${entry.label}, ${entry.typeLabel}` : ', sin feriado'}`}
            onClick={choose}
            className={cn(
              'group relative flex min-h-14 w-full flex-col items-start justify-start gap-0.5 overflow-hidden rounded-card border border-transparent p-1.5 text-left font-normal transition-colors sm:min-h-20 sm:p-2',
              'focus-visible:border-transparent focus-visible:ring-0 focus-visible:outline-2 focus-visible:outline-solid focus-visible:outline-offset-2 focus-visible:outline-(--focus-ring)',
              entry ? cn('hover:bg-transparent dark:hover:bg-transparent', entry.cellClass) : weekend ? 'border-transparent bg-neutral-bg/70 hover:border-border hover:bg-surface dark:hover:bg-surface' : 'border-transparent bg-neutral-bg/35 hover:border-border hover:bg-surface dark:hover:bg-surface',
              entry && 'hover:brightness-95',
              selected && 'border-2 border-ink shadow-popover focus-visible:border-ink',
            )}
          >
            <span
              className={cn(
                'grid size-6 flex-none place-items-center rounded-full text-size-13 font-semibold tabular-nums text-ink',
                today && 'bg-ink font-bold text-background',
              )}
            >
              {day}
            </span>
            {entry && (
              <>
                <span className="line-clamp-2 hidden text-size-12 font-semibold leading-tight sm:block" title={entry.label}>
                  {entry.label}
                </span>
                <span
                  aria-hidden="true"
                  className={cn(
                    'grid h-5 sm:absolute sm:right-1 sm:top-1 min-w-5 place-items-center rounded-control border-[1.5px] px-0.5 text-size-12 font-extrabold leading-none',
                    'border-current',
                  )}
                >
                  {entry.chip}
                </span>
              </>
            )}
            {!entry && (
              <Plus
                aria-hidden="true"
                className="absolute bottom-1.5 right-1.5 size-4 text-ink-faint opacity-0 group-hover:opacity-100 group-focus-visible:opacity-100"
              />
            )}
          </Button>
        );
      }}
    />
  );
}
