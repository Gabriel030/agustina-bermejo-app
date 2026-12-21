import { useId, useRef, useState } from 'react';
import { CalendarDays, ChevronLeft, ChevronRight } from 'lucide-react';
import { MonthDayGrid } from '@/components/MonthDayGrid';
import { FieldError } from '@/components/FieldError';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Popover, PopoverContent, PopoverTrigger } from '@/components/ui/popover';
import { Sheet, SheetContent, SheetHeader, SheetTitle } from '@/components/ui/sheet';
import { useMediaQuery } from '@/hooks/useMediaQuery';
import { NOMBRES_MES, isoToDisplay, parseTypedDate, toIsoDate } from '@/lib/calendario';
import { cn } from '@/lib/utils';

const MOBILE_QUERY = '(max-width: 767px)';
const ISO_PATTERN = /^\d{4}-\d{2}-\d{2}$/;

function todayIsoDate() {
  const now = new Date();
  return toIsoDate(now.getFullYear(), now.getMonth(), now.getDate());
}

function outOfRange(iso, min, max) {
  return Boolean((min && iso < min) || (max && iso > max));
}

function CalendarPanel({ value, min, max, onPick, onClear }) {
  const reference = value && ISO_PATTERN.test(value) ? value : todayIsoDate();
  const [view, setView] = useState({ year: Number(reference.slice(0, 4)), month: Number(reference.slice(5, 7)) - 1 });
  const today = todayIsoDate();

  function shift(delta) {
    const target = new Date(view.year, view.month + delta, 1);
    setView({ year: target.getFullYear(), month: target.getMonth() });
  }

  const initialFocusDay = value && value.startsWith(`${view.year}-${String(view.month + 1).padStart(2, '0')}`)
    ? Number(value.slice(8, 10))
    : 1;

  return (
    <div className="flex flex-col gap-2" data-slot="date-picker-calendar">
      <div className="flex items-center justify-between gap-2">
        <Button type="button" variant="ghost" size="icon" className="pointer-coarse:size-11" aria-label="Mes anterior" onClick={() => shift(-1)}>
          <ChevronLeft />
        </Button>
        <h3 aria-live="polite" className="text-center font-heading text-sm font-bold text-ink">
          {NOMBRES_MES[view.month]} {view.year}
        </h3>
        <Button type="button" variant="ghost" size="icon" className="pointer-coarse:size-11" aria-label="Mes siguiente" onClick={() => shift(1)}>
          <ChevronRight />
        </Button>
      </div>
      <MonthDayGrid
        year={view.year}
        month={view.month}
        selectedIso={value}
        onSelect={(iso) => {
          if (!outOfRange(iso, min, max)) onPick(iso);
        }}
        onNavigate={(year, month) => setView({ year, month })}
        initialFocusDay={initialFocusDay}
        label={`${NOMBRES_MES[view.month]} de ${view.year}`}
        renderDay={({ day, iso, selected, monthName, cellProps, choose }) => {
          const unavailable = outOfRange(iso, min, max);
          return (
            <Button
              type="button"
              variant="ghost"
              size="inline"
              {...cellProps}
              aria-pressed={selected}
              aria-disabled={unavailable || undefined}
              aria-label={`${day} de ${monthName.toLowerCase()}${iso === today ? ', hoy' : ''}${unavailable ? ', no disponible' : ''}${selected ? ', seleccionado' : ''}`}
              onClick={choose}
              className={cn(
                'grid h-10 w-full place-items-center rounded-control text-size-13 font-semibold tabular-nums text-ink pointer-coarse:h-11',
                'hover:bg-row-hover focus-visible:outline-2 focus-visible:outline-solid focus-visible:outline-offset-1 focus-visible:outline-(--focus-ring)',
                iso === today && 'border border-ink',
                unavailable && 'cursor-not-allowed bg-(--disabled-bg) text-(--disabled-fg) hover:bg-(--disabled-bg)',
                selected && 'bg-primary text-primary-foreground hover:bg-primary',
              )}
            >
              {day}
            </Button>
          );
        }}
      />
      <div className="flex items-center justify-between gap-2 pt-1">
        <Button
          type="button"
          variant="ghost"
          className="pointer-coarse:min-h-11"
          disabled={outOfRange(today, min, max)}
          onClick={() => onPick(today)}
        >
          Hoy
        </Button>
        <Button type="button" variant="ghost" className="pointer-coarse:min-h-11" onClick={onClear}>
          Borrar
        </Button>
      </div>
    </div>
  );
}

export function DatePicker({
  value = '',
  onChange,
  min,
  max,
  disabled = false,
  id,
  placeholder = 'dd/mm/aaaa',
  className,
  'aria-label': ariaLabel,
  'aria-invalid': ariaInvalid,
  'aria-describedby': describedBy,
}) {
  const generatedId = useId();
  const inputId = id ?? generatedId;
  const errorId = `${inputId}-date-error`;
  const [open, setOpen] = useState(false);
  const [draft, setDraft] = useState(null);
  const [typedError, setTypedError] = useState('');
  const isMobile = useMediaQuery(MOBILE_QUERY);
  const triggerRef = useRef(null);

  function commitTyped() {
    if (draft === null) return;
    const text = draft.trim();
    if (!text) {
      setDraft(null);
      setTypedError('');
      onChange('');
      return;
    }
    const iso = parseTypedDate(text);
    if (!iso) {
      setTypedError('La fecha no existe. Usá el formato dd/mm/aaaa.');
      onChange('');
      return;
    }
    setDraft(null);
    setTypedError(outOfRange(iso, min, max) ? 'La fecha está fuera del rango permitido.' : '');
    onChange(iso);
  }

  function pick(iso) {
    setDraft(null);
    setTypedError('');
    setOpen(false);
    onChange(iso);
  }

  function clear() {
    setDraft(null);
    setTypedError('');
    setOpen(false);
    onChange('');
  }

  const panel = <CalendarPanel value={value} min={min} max={max} onPick={pick} onClear={clear} />;
  const trigger = (
    <Button
      ref={triggerRef}
      type="button"
      variant="outline"
      size="icon"
      className="pointer-coarse:size-11"
      disabled={disabled}
      aria-label="Abrir calendario"
      aria-haspopup="dialog"
      aria-expanded={open}
      onClick={isMobile ? () => setOpen(true) : undefined}
    >
      <CalendarDays />
    </Button>
  );

  const describedIds = [describedBy, typedError ? errorId : null].filter(Boolean).join(' ') || undefined;

  return (
    <div className={cn('flex flex-col gap-1', className)}>
      <div className="flex items-center gap-1.5">
        <Input
          id={inputId}
          type="text"
          inputMode="numeric"
          autoComplete="off"
          placeholder={placeholder}
          disabled={disabled}
          aria-label={ariaLabel}
          aria-invalid={ariaInvalid || Boolean(typedError) || undefined}
          aria-describedby={describedIds}
          className="min-h-10 w-36 pointer-coarse:min-h-11"
          value={draft ?? isoToDisplay(value)}
          onChange={(event) => setDraft(event.target.value)}
          onBlur={commitTyped}
        />
        {isMobile ? (
          <>
            {trigger}
            <Sheet open={open} onOpenChange={setOpen}>
              <SheetContent
                side="bottom"
                className="p-4"
                onCloseAutoFocus={(event) => {
                  event.preventDefault();
                  triggerRef.current?.focus();
                }}
              >
                <SheetHeader className="p-0">
                  <SheetTitle>Elegir fecha</SheetTitle>
                </SheetHeader>
                {panel}
              </SheetContent>
            </Sheet>
          </>
        ) : (
          <Popover open={open} onOpenChange={setOpen}>
            <PopoverTrigger asChild>{trigger}</PopoverTrigger>
            <PopoverContent align="start" className="w-80">
              {panel}
            </PopoverContent>
          </Popover>
        )}
      </div>
      <FieldError id={errorId}>{typedError}</FieldError>
    </div>
  );
}
