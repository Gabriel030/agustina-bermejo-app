import { useEffect, useId, useRef, useState } from 'react';
import { Funnel } from 'lucide-react';
import { Popover, PopoverContent, PopoverTrigger } from '@/components/ui/popover';
import { Checkbox } from '@/components/ui/checkbox';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { cn } from '@/lib/utils';
import { activeFilterBadge, isFilterActive, normalizeRange, rangeError } from './filterState';

export const FILTER_DEBOUNCE_MS = 300;

const EMPTY_RANGE = { from: '', to: '' };

function useLatest(value) {
  const ref = useRef(value);
  useEffect(() => {
    ref.current = value;
  });
  return ref;
}

function SingleSelectFilterBody({ options, selected, onChange, touch }) {
  const chosen = selected?.[0];
  return (
    <>
      <div className="flex max-h-60 flex-col overflow-y-auto">
        {options.map((option) => (
          <label
            key={String(option.value)}
            className={cn(
              'flex cursor-pointer items-center gap-2 rounded-control px-2 py-1.5 text-sm text-ink hover:bg-neutral-bg pointer-coarse:min-h-11',
              touch && 'min-h-11',
            )}
          >
            <Checkbox
              checked={chosen === option.value}
              onCheckedChange={() => onChange(chosen === option.value ? undefined : [option.value])}
            />
            <span className="min-w-0 flex-1 truncate">{option.label}</span>
            {option.count != null && <span className="text-xs tabular-nums text-ink-faint">{option.count}</span>}
          </label>
        ))}
      </div>
      {chosen !== undefined && (
        <Button type="button" variant="ghost" size="xs" className="self-start pointer-coarse:min-h-11" onClick={() => onChange(undefined)}>
          Limpiar filtro
        </Button>
      )}
    </>
  );
}

function SelectFilterBody({ options, selected, onChange, touch }) {
  const allValues = options.map((option) => option.value);
  const effectiveSelected = selected ?? allValues;
  const allChecked = allValues.every((value) => effectiveSelected.includes(value));
  const noneChecked = allValues.every((value) => !effectiveSelected.includes(value));
  const isFiltering = selected != null && !(allChecked && effectiveSelected.length === allValues.length);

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

  const rowClass = cn(
    'flex cursor-pointer items-center gap-2 rounded-control px-2 py-1.5 text-sm text-ink hover:bg-neutral-bg pointer-coarse:min-h-11',
    touch && 'min-h-11',
  );

  return (
    <>
      <label className={cn(rowClass, 'font-semibold')}>
        <Checkbox checked={allChecked || (noneChecked ? false : 'indeterminate')} onCheckedChange={toggleAll} />
        Seleccionar todo
      </label>
      <div className="flex max-h-60 flex-col overflow-y-auto border-t border-border pt-1">
        {options.map((option) => (
          <label key={String(option.value)} className={rowClass}>
            <Checkbox checked={effectiveSelected.includes(option.value)} onCheckedChange={() => toggleOne(option.value)} />
            <span className="min-w-0 flex-1 truncate">{option.label}</span>
            {option.count != null && <span className="text-xs tabular-nums text-ink-faint">{option.count}</span>}
          </label>
        ))}
      </div>
      {isFiltering && (
        <Button type="button" variant="ghost" size="xs" className="self-start pointer-coarse:min-h-11" onClick={() => onChange(undefined)}>
          Limpiar filtro
        </Button>
      )}
    </>
  );
}

function TextFilterBody({ label, selected, onChange }) {
  const [draft, setDraft] = useState(null);
  const onChangeRef = useLatest(onChange);
  const value = draft ?? selected ?? '';

  useEffect(() => {
    if (draft === null) return undefined;
    const timer = setTimeout(() => {
      onChangeRef.current(draft.trim() === '' ? undefined : draft);
      setDraft(null);
    }, FILTER_DEBOUNCE_MS);
    return () => clearTimeout(timer);
  }, [draft, onChangeRef]);

  function clear() {
    setDraft(null);
    onChange(undefined);
  }

  return (
    <>
      <Input
        type="search"
        aria-label={`Buscar en ${label}`}
        placeholder="Contiene…"
        value={value}
        className="pointer-coarse:h-11"
        onChange={(event) => setDraft(event.target.value)}
      />
      {isFilterActive(selected) && (
        <Button type="button" variant="ghost" size="xs" className="self-start pointer-coarse:min-h-11" onClick={clear}>
          Limpiar filtro
        </Button>
      )}
    </>
  );
}

function RangeFilterBody({ label, rangeKind, selected, onChange }) {
  const [draft, setDraft] = useState(null);
  const onChangeRef = useLatest(onChange);
  const errorId = useId();
  const value = draft ?? selected ?? EMPTY_RANGE;
  const error = rangeError(rangeKind, value);
  const isDate = rangeKind === 'date';
  const isMoney = rangeKind === 'amount';

  useEffect(() => {
    if (draft === null || rangeError(rangeKind, draft)) return undefined;
    const timer = setTimeout(() => {
      onChangeRef.current(normalizeRange(draft));
      setDraft(null);
    }, FILTER_DEBOUNCE_MS);
    return () => clearTimeout(timer);
  }, [draft, rangeKind, onChangeRef]);

  function edit(bound, next) {
    setDraft({ ...EMPTY_RANGE, ...value, [bound]: next });
  }

  function clear() {
    setDraft(null);
    onChange(undefined);
  }

  const fieldProps = {
    type: isDate ? 'date' : 'number',
    ...(isDate ? {} : isMoney ? { step: 'any', inputMode: 'decimal' } : { min: 0, step: 1, inputMode: 'numeric' }),
    'aria-invalid': error ? true : undefined,
    'aria-describedby': error ? errorId : undefined,
    className: cn('pointer-coarse:h-11', isMoney && 'pl-6'),
  };

  const fields = [
    { bound: 'from', text: 'Desde' },
    { bound: 'to', text: 'Hasta' },
  ];

  return (
    <>
      {fields.map(({ bound, text }) => (
        <label key={bound} className="flex flex-col gap-1 text-xs font-semibold text-ink-soft">
          {text}
          <span className="relative block">
            {isMoney && (
              <span aria-hidden="true" className="pointer-events-none absolute top-1/2 left-2.5 -translate-y-1/2 text-sm text-ink-faint">
                $
              </span>
            )}
            <Input {...fieldProps} aria-label={`${label}: ${text.toLowerCase()}`} value={value[bound] ?? ''} onChange={(event) => edit(bound, event.target.value)} />
          </span>
        </label>
      ))}
      {error && (
        <p id={errorId} role="alert" className="text-xs font-semibold text-danger">
          {error}
        </p>
      )}
      {(isFilterActive(selected) || draft !== null) && (
        <Button type="button" variant="ghost" size="xs" className="self-start pointer-coarse:min-h-11" onClick={clear}>
          Limpiar filtro
        </Button>
      )}
    </>
  );
}

export function ColumnFilterBody({ type = 'select', label, options = [], selected, onChange, rangeKind = 'amount', touch = false, single = false }) {
  if (type === 'text') return <TextFilterBody label={label} selected={selected} onChange={onChange} />;
  if (type === 'range') return <RangeFilterBody label={label} rangeKind={rangeKind} selected={selected} onChange={onChange} />;
  if (single) return <SingleSelectFilterBody options={options} selected={selected} onChange={onChange} touch={touch} />;
  return <SelectFilterBody options={options} selected={selected} onChange={onChange} touch={touch} />;
}

function selectIsFiltering(options, selected, single) {
  if (selected == null) return false;
  if (single) return selected.length > 0;
  const allValues = options.map((option) => option.value);
  return !(selected.length === allValues.length && allValues.every((value) => selected.includes(value)));
}

export function ColumnFilter({ label, options = [], selected, onChange, triggerLabel, type = 'select', rangeKind = 'amount', single = false }) {
  const [open, setOpen] = useState(false);
  const isFiltering = type === 'select' ? selectIsFiltering(options, selected, single) : isFilterActive(selected);
  const badge = isFiltering ? activeFilterBadge(selected) : 0;
  const accessibleName = `Filtrar por ${label}${isFiltering ? ' (filtro activo)' : ''}`;

  return (
    <Popover open={open} onOpenChange={setOpen}>
      <PopoverTrigger asChild>
        {triggerLabel ? (
          <Button
            type="button"
            variant="outline"
            aria-label={accessibleName}
            data-filtering={isFiltering}
            className={cn('min-h-11 gap-1.5 px-3 font-semibold text-ink-soft', isFiltering && 'border-primary bg-accent-soft text-primary')}
          >
            <Funnel className={cn('size-4', isFiltering && 'fill-current')} />
            {triggerLabel}
            {isFiltering && <span className="tabular-nums">({badge})</span>}
          </Button>
        ) : (
          <button
            type="button"
            aria-label={accessibleName}
            data-filtering={isFiltering}
            className={cn(
              'relative inline-flex h-6 min-w-6 items-center justify-center gap-0.5 rounded-control px-1 text-ink-faint transition-colors max-md:after:absolute max-md:after:-inset-2.5 pointer-coarse:after:absolute pointer-coarse:after:-inset-2.5 hover:bg-neutral-bg hover:text-ink focus-visible:ring-0 focus-visible:outline-2 focus-visible:outline-solid focus-visible:outline-offset-2 focus-visible:outline-(--focus-ring)',
              isFiltering && 'bg-accent-soft text-primary',
            )}
          >
            <Funnel className={cn('size-3.5', isFiltering && 'fill-current')} />
            {isFiltering && <span className="text-size-12 leading-none font-bold tabular-nums">{badge}</span>}
          </button>
        )}
      </PopoverTrigger>
      <PopoverContent align="start" className="w-60 gap-1 bg-dialog-bg p-2" aria-label={`Filtro de ${label}`}>
        <ColumnFilterBody type={type} label={label} options={options} selected={selected} onChange={onChange} rangeKind={rangeKind} touch={Boolean(triggerLabel)} single={single} />
        <Button type="button" variant="outline" size="sm" className="mt-1 self-end pointer-coarse:min-h-11" onClick={() => setOpen(false)}>
          Listo
        </Button>
      </PopoverContent>
    </Popover>
  );
}
