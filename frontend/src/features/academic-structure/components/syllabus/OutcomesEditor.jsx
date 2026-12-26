import { useFieldArray } from 'react-hook-form';
import { ArrowDown, ArrowUp, X } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';

const EMPTY_OUTCOME = { text: '' };

function OutcomeRow({ form, index, count, disabled, onMove, onRemove }) {
  return (
    <li className="flex items-center gap-2">
      <span className="flex size-7 shrink-0 items-center justify-center rounded-full bg-neutral-bg text-size-12 font-bold text-ink-soft tabular-nums">
        {index + 1}
      </span>
      <Input
        aria-label={`Resultado de aprendizaje ${index + 1}`}
        disabled={disabled}
        className="min-w-0 flex-1"
        {...form.register(`learningOutcomes.${index}.text`)}
      />
      <Button type="button" variant="ghost" size="icon" aria-label="Subir resultado" disabled={disabled || index === 0} onClick={() => onMove(index, index - 1)}>
        <ArrowUp aria-hidden="true" />
      </Button>
      <Button
        type="button"
        variant="ghost"
        size="icon"
        aria-label="Bajar resultado"
        disabled={disabled || index === count - 1}
        onClick={() => onMove(index, index + 1)}
      >
        <ArrowDown aria-hidden="true" />
      </Button>
      <Button type="button" variant="ghost-destructive" size="icon" aria-label="Quitar resultado" disabled={disabled} onClick={() => onRemove(index)}>
        <X aria-hidden="true" />
      </Button>
    </li>
  );
}

export function OutcomesEditor({ form, disabled }) {
  const { fields, append, move, remove } = useFieldArray({ control: form.control, name: 'learningOutcomes', keyName: 'fieldKey' });
  return (
    <div className="flex flex-col gap-3">
      <ol className="flex flex-col gap-2">
        {fields.map((field, index) => (
          <OutcomeRow key={field.fieldKey} form={form} index={index} count={fields.length} disabled={disabled} onMove={move} onRemove={remove} />
        ))}
      </ol>
      <div>
        <Button type="button" variant="outline" size="sm" disabled={disabled} onClick={() => append(EMPTY_OUTCOME)}>
          Agregar resultado
        </Button>
      </div>
    </div>
  );
}
