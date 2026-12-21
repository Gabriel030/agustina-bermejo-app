import { useState } from 'react';
import { FieldError } from '@/components/FieldError';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { Sheet, SheetContent, SheetDescription, SheetFooter, SheetHeader, SheetTitle } from '@/components/ui/sheet';
import { Switch } from '@/components/ui/switch';
import { useMediaQuery } from '@/hooks/useMediaQuery';
import { CEILING_ASSUMPTIONS } from '@/features/billing/hooks/useForecast';
import { percentError, percentOf } from './forecastView';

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

function AssumptionsForm({ assumptions, onApply, onCancel }) {
  const [mora, setMora] = useState(String(assumptions.moraPercent));
  const [drop, setDrop] = useState(String(assumptions.dropPercent));
  const [scheduledIncreases, setScheduledIncreases] = useState(assumptions.scheduledIncreases);
  const invalid = Boolean(percentError(mora) || percentError(drop));

  const apply = (event) => {
    event.preventDefault();
    if (invalid) return;
    onApply({ moraPercent: percentOf(mora), dropPercent: percentOf(drop), scheduledIncreases });
  };

  const restore = () => {
    setMora(String(CEILING_ASSUMPTIONS.moraPercent));
    setDrop(String(CEILING_ASSUMPTIONS.dropPercent));
    setScheduledIncreases(CEILING_ASSUMPTIONS.scheduledIncreases);
  };

  return (
    <form onSubmit={apply} className="flex flex-col gap-5 px-4 pb-4">
      <PercentField id="forecast-mora" label="Mora (%)" hint="Parte de lo proyectado que no se cobra a tiempo." value={mora} onChange={setMora} />
      <PercentField id="forecast-drop" label="Bajas por mes (%)" hint="Se acumulan mes a mes desde el primer mes proyectado." value={drop} onChange={setDrop} />
      <div className="flex items-center justify-between gap-3">
        <Label htmlFor="forecast-increases">Incluir aumentos programados</Label>
        <Switch id="forecast-increases" checked={scheduledIncreases} onCheckedChange={setScheduledIncreases} />
      </div>
      <SheetFooter className="flex-row justify-between gap-2 p-0">
        <Button type="button" variant="ghost" onClick={restore}>
          Volver al techo
        </Button>
        <div className="flex gap-2">
          <Button type="button" variant="outline" onClick={onCancel}>
            Cancelar
          </Button>
          <Button type="submit" disabled={invalid}>
            Aplicar
          </Button>
        </div>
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
          <SheetDescription>Solo cambian lo proyectado: lo cobrado y lo emitido quedan igual.</SheetDescription>
        </SheetHeader>
        {open && <AssumptionsForm assumptions={assumptions} onApply={onApply} onCancel={() => onOpenChange(false)} />}
      </SheetContent>
    </Sheet>
  );
}
