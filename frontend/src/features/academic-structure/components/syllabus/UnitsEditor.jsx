import { useEffect, useId, useState } from 'react';
import { useFieldArray, useWatch } from 'react-hook-form';
import { ArrowDown, ArrowUp, ChevronDown, X } from 'lucide-react';
import ConfirmActionDialog from '@/components/ConfirmActionDialog';
import { FormField } from '@/features/academic-structure/components/FormField';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Textarea } from '@/components/ui/textarea';
import { cn } from '@/lib/utils';

const EMPTY_UNIT = { title: '', content: '', topics: '' };
const NO_OPEN_UNIT = -1;

function unitDisplayTitle(unit) {
  return unit.title.trim().length > 0 ? unit.title : 'Sin título';
}

function UnitHeader({ index, count, unit, isOpen, panelId, disabled, onToggle, onMoveUp, onMoveDown, onRemove }) {
  const hasTitle = unit.title.trim().length > 0;
  const summary = unit.content.replace(/\s+/g, ' ').trim();
  const label = `${index + 1}: ${unitDisplayTitle(unit)}`;
  return (
    <div className="flex items-center gap-2 p-2 max-md:gap-3">
      <Button
        type="button"
        variant="row"
        size="row"
        aria-expanded={isOpen}
        aria-controls={panelId}
        onClick={onToggle}
        className="min-w-0 flex-1 items-center justify-start text-left"
      >
        <span className="min-w-0 flex-1">
          <b className={cn('block truncate text-size-14 font-bold', hasTitle ? 'text-ink' : 'text-tone-warning-fg')}>
            {unitDisplayTitle(unit)}
          </b>
          <small className="block truncate text-size-12 text-ink-faint">{summary.length > 0 ? summary : 'Sin contenido todavía'}</small>
        </span>
        <ChevronDown aria-hidden="true" className={cn('size-4 shrink-0 text-ink-faint transition-transform', isOpen && 'rotate-180')} />
      </Button>
      <Button type="button" variant="ghost" size="icon" aria-label={`Subir unidad ${label}`} disabled={disabled || index === 0} onClick={onMoveUp}>
        <ArrowUp aria-hidden="true" />
      </Button>
      <Button
        type="button"
        variant="ghost"
        size="icon"
        aria-label={`Bajar unidad ${label}`}
        disabled={disabled || index === count - 1}
        onClick={onMoveDown}
      >
        <ArrowDown aria-hidden="true" />
      </Button>
      <Button type="button" variant="ghost-destructive" size="icon" aria-label={`Quitar unidad ${label}`} disabled={disabled} onClick={onRemove}>
        <X aria-hidden="true" />
      </Button>
    </div>
  );
}

function UnitAccordionItem({ form, index, unit, count, isOpen, showError, disabled, focusRequest, onToggle, onMove, onRemove }) {
  const panelId = useId();
  const titleId = `syllabus-unit-title-${index}`;
  const errorId = `${titleId}-error`;

  useEffect(() => {
    if (focusRequest?.index === index) document.getElementById(titleId)?.focus();
  }, [focusRequest, index, titleId]);

  return (
    <li className={cn('rounded-card border border-border', showError && 'border-tone-danger-mark')}>
      <UnitHeader
        index={index}
        count={count}
        unit={unit}
        isOpen={isOpen}
        panelId={panelId}
        disabled={disabled}
        onToggle={onToggle}
        onMoveUp={() => onMove(index, index - 1)}
        onMoveDown={() => onMove(index, index + 1)}
        onRemove={() => onRemove(index)}
      />
      {isOpen && (
        <div id={panelId} className="flex flex-col gap-3 border-t border-border p-4">
          <FormField id={titleId} label="Título de la unidad" plainLabel error={showError ? 'Poné un título para poder publicar.' : undefined}>
            <Input
              id={titleId}
              disabled={disabled}
              aria-invalid={showError ? 'true' : undefined}
              aria-describedby={showError ? errorId : undefined}
              {...form.register(`units.${index}.title`)}
            />
          </FormField>
          <FormField id={`syllabus-unit-content-${index}`} label="Contenido" plainLabel>
            <Textarea
              id={`syllabus-unit-content-${index}`}
              rows={5}
              disabled={disabled}
              placeholder="Pegá el texto completo del bloque"
              {...form.register(`units.${index}.content`)}
            />
          </FormField>
          <FormField id={`syllabus-unit-topics-${index}`} label="Temas (opcional, uno por renglón)" plainLabel>
            <Textarea id={`syllabus-unit-topics-${index}`} rows={2} disabled={disabled} {...form.register(`units.${index}.topics`)} />
          </FormField>
        </div>
      )}
    </li>
  );
}

function hasContent(unit) {
  return unit.title.trim().length > 0 || unit.content.trim().length > 0 || unit.topics.trim().length > 0;
}

function RemoveUnitDialog({ unit, index, onCancel, onConfirm }) {
  return (
    <ConfirmActionDialog
      open
      onOpenChange={(open) => {
        if (!open) onCancel();
      }}
      title={`¿Quitar la unidad ${index + 1}?`}
      description={`Se pierde el contenido de «${unitDisplayTitle(unit)}».`}
      confirmLabel="Quitar unidad"
      onConfirm={onConfirm}
    />
  );
}

export function UnitsEditor({ form, disabled, openUnitIndex, showErrors, focusRequest, onOpenUnitChange }) {
  const { fields, append, move, remove } = useFieldArray({ control: form.control, name: 'units', keyName: 'fieldKey' });
  const units = useWatch({ control: form.control, name: 'units' });
  const [pendingRemovalIndex, setPendingRemovalIndex] = useState(null);

  function moveUnit(from, to) {
    move(from, to);
    onOpenUnitChange(NO_OPEN_UNIT);
  }

  function removeUnit(index) {
    remove(index);
    setPendingRemovalIndex(null);
    onOpenUnitChange(NO_OPEN_UNIT);
  }

  function requestRemoval(index) {
    if (hasContent(units[index] ?? EMPTY_UNIT)) {
      setPendingRemovalIndex(index);
      return;
    }
    removeUnit(index);
  }

  function addUnit() {
    append(EMPTY_UNIT);
    onOpenUnitChange(fields.length);
  }

  const pendingUnit = pendingRemovalIndex === null ? null : (units[pendingRemovalIndex] ?? EMPTY_UNIT);

  return (
    <div className="flex flex-col gap-3">
      <ol className="flex flex-col gap-2">
        {fields.map((field, index) => (
          <UnitAccordionItem
            key={field.fieldKey}
            form={form}
            index={index}
            unit={units[index] ?? EMPTY_UNIT}
            count={fields.length}
            isOpen={openUnitIndex === index}
            showError={showErrors && (units[index]?.title ?? '').trim().length === 0}
            disabled={disabled}
            focusRequest={focusRequest}
            onToggle={() => onOpenUnitChange(openUnitIndex === index ? NO_OPEN_UNIT : index)}
            onMove={moveUnit}
            onRemove={requestRemoval}
          />
        ))}
      </ol>
      <div>
        <Button type="button" variant="outline" size="sm" disabled={disabled} onClick={addUnit}>
          Agregar unidad
        </Button>
      </div>
      {pendingUnit && (
        <RemoveUnitDialog unit={pendingUnit} index={pendingRemovalIndex} onCancel={() => setPendingRemovalIndex(null)} onConfirm={() => removeUnit(pendingRemovalIndex)} />
      )}
    </div>
  );
}
