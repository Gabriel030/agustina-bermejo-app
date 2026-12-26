import { useId } from 'react';
import { useFieldArray, useWatch } from 'react-hook-form';
import { ArrowDown, ArrowUp, ChevronDown, X } from 'lucide-react';
import { FormField } from '@/features/academic-structure/components/FormField';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Textarea } from '@/components/ui/textarea';
import { cn } from '@/lib/utils';

const EMPTY_UNIT = { title: '', content: '', topics: '' };
const NO_OPEN_UNIT = -1;

function UnitHeader({ title, content, isOpen, panelId, disabled, isFirst, isLast, onToggle, onMoveUp, onMoveDown, onRemove }) {
  const hasTitle = title.trim().length > 0;
  const summary = content.replace(/\s+/g, ' ').trim();
  return (
    <div className="flex items-center gap-2 p-2">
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
            {hasTitle ? title : 'Sin título'}
          </b>
          <small className="block truncate text-size-12 text-ink-faint">{summary.length > 0 ? summary : 'Sin contenido todavía'}</small>
        </span>
        <ChevronDown aria-hidden="true" className={cn('size-4 shrink-0 text-ink-faint transition-transform', isOpen && 'rotate-180')} />
      </Button>
      <Button type="button" variant="ghost" size="icon" aria-label="Subir unidad" disabled={disabled || isFirst} onClick={onMoveUp}>
        <ArrowUp aria-hidden="true" />
      </Button>
      <Button type="button" variant="ghost" size="icon" aria-label="Bajar unidad" disabled={disabled || isLast} onClick={onMoveDown}>
        <ArrowDown aria-hidden="true" />
      </Button>
      <Button type="button" variant="ghost-destructive" size="icon" aria-label="Quitar unidad" disabled={disabled} onClick={onRemove}>
        <X aria-hidden="true" />
      </Button>
    </div>
  );
}

function UnitAccordionItem({ form, index, unit, count, isOpen, showError, disabled, onToggle, onMove, onRemove }) {
  const panelId = useId();
  const titleId = `syllabus-unit-title-${index}`;
  const errorId = `${titleId}-error`;
  return (
    <li className={cn('rounded-card border border-border', showError && 'border-tone-danger-mark')}>
      <UnitHeader
        title={unit.title}
        content={unit.content}
        isOpen={isOpen}
        panelId={panelId}
        disabled={disabled}
        isFirst={index === 0}
        isLast={index === count - 1}
        onToggle={onToggle}
        onMoveUp={() => onMove(index, index - 1)}
        onMoveDown={() => onMove(index, index + 1)}
        onRemove={() => onRemove(index)}
      />
      {isOpen && (
        <div id={panelId} className="flex flex-col gap-3 border-t border-border p-4">
          <FormField
            id={titleId}
            label="Título de la unidad"
            plainLabel
            error={showError ? 'Poné un título para poder publicar.' : undefined}
          >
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

export function UnitsEditor({ form, disabled, openUnitIndex, showErrors, onOpenUnitChange }) {
  const { fields, append, move, remove } = useFieldArray({ control: form.control, name: 'units', keyName: 'fieldKey' });
  const units = useWatch({ control: form.control, name: 'units' });

  function moveUnit(from, to) {
    move(from, to);
    onOpenUnitChange(NO_OPEN_UNIT);
  }

  function removeUnit(index) {
    remove(index);
    onOpenUnitChange(NO_OPEN_UNIT);
  }

  function addUnit() {
    append(EMPTY_UNIT);
    onOpenUnitChange(fields.length);
  }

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
            onToggle={() => onOpenUnitChange(openUnitIndex === index ? NO_OPEN_UNIT : index)}
            onMove={moveUnit}
            onRemove={removeUnit}
          />
        ))}
      </ol>
      <div>
        <Button type="button" variant="outline" size="sm" disabled={disabled} onClick={addUnit}>
          Agregar unidad
        </Button>
      </div>
    </div>
  );
}
