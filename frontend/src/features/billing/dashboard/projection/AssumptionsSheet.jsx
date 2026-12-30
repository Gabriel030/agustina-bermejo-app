import { useState } from 'react';
import { FieldError } from '@/components/FieldError';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { Sheet, SheetContent, SheetDescription, SheetFooter, SheetHeader, SheetTitle } from '@/components/ui/sheet';
import { NativeSelect } from '@/components/ui/native-select';
import { useMediaQuery } from '@/hooks/useMediaQuery';
import { ChoiceChip } from '@/components/ChoiceChip';
import { formatShortMonth } from '../dashboardMetrics';
import { PRESETS, horizonMonthsOf, percentError, percentOf, presetAssumptions, presetOf } from './forecastView';

function PercentField({ id, label, hint, value, onChange }) {
  const error = percentError(value);
  const hintId = `${id}-hint`;
  const errorId = `${id}-error`;
  return (
    <div className="flex flex-col gap-1.5">
      <Label htmlFor={id}>{label}</Label>
      <Input
        id={id}
        inputMode="decimal"
        value={value}
        onChange={(event) => onChange(event.target.value)}
        aria-invalid={error ? true : undefined}
        aria-describedby={error ? `${hintId} ${errorId}` : hintId}
        className="tabular-nums"
      />
      <p id={hintId} className="text-size-12 text-ink-soft">
        {hint}
      </p>
      {error && <FieldError id={errorId}>{error}</FieldError>}
    </div>
  );
}

const FIELD_NAMES = ['moraPercent', 'dropPercentYear', 'increasePercent'];

function formOf(assumptions) {
  return {
    moraPercent: String(assumptions.moraPercent),
    dropPercentYear: String(assumptions.dropPercentYear),
    increasePercent: String(assumptions.increasePercent),
    increaseFrom: assumptions.increaseFrom,
  };
}

function AssumptionsForm({ assumptions, onApply, onCancel }) {
  const [values, setValues] = useState(() => formOf(assumptions));
  const [presetId, setPresetId] = useState(() => presetOf(assumptions)?.id ?? null);
  const months = horizonMonthsOf();
  const invalid = FIELD_NAMES.some((name) => Boolean(percentError(values[name])));

  const edit = (name) => (value) => {
    setValues((current) => ({ ...current, [name]: value }));
    setPresetId(null);
  };

  const choosePreset = (id) => {
    setValues(formOf(presetAssumptions(id)));
    setPresetId(id);
  };

  const apply = (event) => {
    event.preventDefault();
    if (invalid) return;
    onApply({
      moraPercent: percentOf(values.moraPercent),
      dropPercentYear: percentOf(values.dropPercentYear),
      increasePercent: percentOf(values.increasePercent),
      increaseFrom: values.increaseFrom,
    });
  };

  return (
    <form onSubmit={apply} className="flex flex-col gap-5 px-4 pb-4">
      <div role="group" aria-label="Escenario" className="flex flex-wrap gap-2">
        {PRESETS.map((preset) => (
          <ChoiceChip key={preset.id} selected={presetId === preset.id} onClick={() => choosePreset(preset.id)}>
            {preset.label}
          </ChoiceChip>
        ))}
      </div>
      <PercentField id="forecast-mora" label="Mora (%)" hint="Parte de lo emitido que no se cobra." value={values.moraPercent} onChange={edit('moraPercent')} />
      <PercentField id="forecast-drop" label="Bajas en 12 meses (%)" hint="Alumnos que abandonan a lo largo de los 12 meses." value={values.dropPercentYear} onChange={edit('dropPercentYear')} />
      <PercentField id="forecast-increase" label="Aumento programado (%)" hint="Sobre lo que todavía no se emitió." value={values.increasePercent} onChange={edit('increasePercent')} />
      <div className="flex flex-col gap-1.5">
        <Label htmlFor="forecast-increase-from">Desde el mes</Label>
        <NativeSelect id="forecast-increase-from" value={values.increaseFrom} onChange={(event) => edit('increaseFrom')(event.target.value)}>
          {months.map((month) => (
            <option key={month} value={month}>
              {formatShortMonth(month)}
            </option>
          ))}
        </NativeSelect>
        <p id="forecast-increase-from-hint" className="text-size-12 text-ink-soft">Mes en que entra el aumento.</p>
      </div>
      <SheetFooter className="flex-row justify-end gap-2 p-0">
        <Button type="button" variant="outline" onClick={onCancel}>
          Cancelar
        </Button>
        <Button type="submit" disabled={invalid}>
          Aplicar
        </Button>
      </SheetFooter>
    </form>
  );
}

export function AssumptionsSheet({ open, onOpenChange, assumptions, onApply }) {
  const compact = useMediaQuery('(max-width: 639px)');
  return (
    <Sheet open={open} onOpenChange={onOpenChange}>
      <SheetContent side={compact ? 'bottom' : 'right'} className="w-full overflow-y-auto sm:max-w-md">
        <SheetHeader>
          <SheetTitle>Supuestos de la proyección</SheetTitle>
          <SheetDescription>Solo cambian lo proyectado: lo cobrado y lo emitido quedan igual. Se aplican al tocar Aplicar.</SheetDescription>
        </SheetHeader>
        {open && <AssumptionsForm assumptions={assumptions} onApply={onApply} onCancel={() => onOpenChange(false)} />}
      </SheetContent>
    </Sheet>
  );
}
