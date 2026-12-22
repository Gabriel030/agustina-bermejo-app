import { useState } from 'react';
import { X } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { RadioGroup, RadioGroupItem } from '@/components/ui/radio-group';
import { Sheet, SheetClose, SheetContent, SheetDescription, SheetHeader, SheetTitle } from '@/components/ui/sheet';
import { FieldError } from '@/components/FieldError';
import { Notice } from '@/components/Notice';
import { useMediaQuery } from '@/hooks/useMediaQuery';
import {
  NAME_MAX_LENGTH,
  WEIGHT_PRESETS,
  formatWeight,
  presetKeyOf,
  validateCustomWeight,
  validateTypeName,
  weightOfDraft,
} from '@/features/attendance/lib/absenceTypes';

function toDraft(type) {
  if (!type) return { name: '', preset: 'full', custom: '' };
  const preset = presetKeyOf(type.weight);
  return { name: type.name, preset, custom: preset === 'other' ? formatWeight(type.weight) : '' };
}

function SheetForm({ type, onSubmit, pending, serverError, onToggleActive }) {
  const [draft, setDraft] = useState(() => toDraft(type));
  const [touched, setTouched] = useState(false);
  const nameError = validateTypeName(draft.name);
  const weightError = draft.preset === 'other' ? validateCustomWeight(draft.custom) : null;

  function submit(event) {
    event.preventDefault();
    setTouched(true);
    if (nameError || weightError) return;
    onSubmit({ name: draft.name.trim(), weight: weightOfDraft(draft.preset, draft.custom) });
  }

  return (
    <form onSubmit={submit} className="flex flex-col gap-5 px-4 pb-6" noValidate>
      <div className="flex flex-col gap-1.5">
        <Label htmlFor="absence-type-name">Nombre</Label>
        <Input
          id="absence-type-name"
          value={draft.name}
          maxLength={NAME_MAX_LENGTH}
          autoComplete="off"
          aria-invalid={touched && nameError ? 'true' : undefined}
          aria-describedby={touched && nameError ? 'absence-type-name-error' : undefined}
          onChange={(event) => setDraft((current) => ({ ...current, name: event.target.value }))}
        />
        <FieldError id="absence-type-name-error">{touched ? nameError : null}</FieldError>
      </div>
      <fieldset className="flex flex-col gap-3">
        <legend className="mb-1 text-size-14 font-medium text-ink">Ponderación</legend>
        <RadioGroup
          value={draft.preset}
          onValueChange={(preset) => setDraft((current) => ({ ...current, preset }))}
          aria-label="Ponderación"
          className="gap-3"
        >
          {[...WEIGHT_PRESETS, { key: 'other', label: 'Otro valor', help: 'Un valor entre 0 y 1, con hasta 2 decimales.' }].map((option) => (
            <Label key={option.key} htmlFor={`weight-${option.key}`} className="w-auto cursor-pointer items-start gap-2.5">
              <RadioGroupItem id={`weight-${option.key}`} value={option.key} className="mt-0.5" />
              <span className="flex flex-col">
                <b className="text-size-13-5">{option.label}</b>
                <span className="text-size-12-5 font-normal text-ink-soft">{option.help}</span>
              </span>
            </Label>
          ))}
        </RadioGroup>
        {draft.preset === 'other' && (
          <div className="flex flex-col gap-1.5 pl-6">
            <Input
              inputMode="decimal"
              className="w-32"
              placeholder="0,25"
              aria-label="Valor de la ponderación"
              value={draft.custom}
              aria-invalid={touched && weightError ? 'true' : undefined}
              onChange={(event) => setDraft((current) => ({ ...current, custom: event.target.value }))}
            />
            <FieldError>{touched ? weightError : null}</FieldError>
          </div>
        )}
      </fieldset>
      {serverError && <Notice tone="danger" role="alert">{serverError}</Notice>}
      {type && (
        <Button type="button" variant="outline" className="self-start" disabled={pending} onClick={() => onToggleActive(type)}>
          {type.active ? 'Desactivar tipo' : 'Reactivar tipo'}
        </Button>
      )}
      <div className="flex flex-col-reverse gap-2 sm:flex-row sm:justify-end">
        <SheetClose asChild>
          <Button type="button" variant="outline" disabled={pending}>Cancelar</Button>
        </SheetClose>
        <Button type="submit" loading={pending}>{type ? 'Guardar cambios' : 'Crear tipo'}</Button>
      </div>
    </form>
  );
}

export function AbsenceTypeSheet({ open, type, onOpenChange, onSubmit, pending, serverError, onToggleActive }) {
  const compact = useMediaQuery('(max-width: 767px)');
  return (
    <Sheet open={open} onOpenChange={onOpenChange}>
      <SheetContent
        side={compact ? 'bottom' : 'right'}
        showCloseButton={false}
        className="data-[side=right]:w-96 data-[side=right]:max-w-full data-[side=bottom]:max-h-[85dvh] data-[side=bottom]:overflow-y-auto data-[side=right]:overflow-y-auto"
      >
        <SheetHeader className="pr-14">
          <SheetTitle>{type ? type.name : 'Nuevo tipo de inasistencia'}</SheetTitle>
          <SheetDescription>Define cuánto pesa esta inasistencia en el límite de inasistencias.</SheetDescription>
        </SheetHeader>
        <SheetClose asChild>
          <Button variant="ghost" size="icon" className="absolute top-2 right-2 size-11" aria-label="Cerrar">
            <X aria-hidden="true" />
          </Button>
        </SheetClose>
        {open && <SheetForm key={type?.id ?? 'new'} type={type} onSubmit={onSubmit} pending={pending} serverError={serverError} onToggleActive={onToggleActive} />}
      </SheetContent>
    </Sheet>
  );
}
