import { useState } from 'react';
import { useFieldArray, useWatch } from 'react-hook-form';
import { ArrowDown, ArrowUp, X } from 'lucide-react';
import ConfirmActionDialog from '@/components/ConfirmActionDialog';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';

const EMPTY_OUTCOME = { text: '' };

function OutcomeRow({ form, index, count, text, disabled, onMove, onRequestRemoval }) {
  const position = index + 1;
  return (
    <li className="flex items-center gap-2 max-md:gap-3">
      <span className="flex size-7 shrink-0 items-center justify-center rounded-full bg-neutral-bg text-size-12 font-bold text-ink-soft tabular-nums">
        {position}
      </span>
      <Input
        aria-label={`Resultado de aprendizaje ${position}`}
        disabled={disabled}
        className="min-w-0 flex-1"
        {...form.register(`learningOutcomes.${index}.text`)}
      />
      <Button type="button" variant="ghost" size="icon" aria-label={`Subir resultado ${position}`} disabled={disabled || index === 0} onClick={() => onMove(index, index - 1)}>
        <ArrowUp aria-hidden="true" />
      </Button>
      <Button
        type="button"
        variant="ghost"
        size="icon"
        aria-label={`Bajar resultado ${position}`}
        disabled={disabled || index === count - 1}
        onClick={() => onMove(index, index + 1)}
      >
        <ArrowDown aria-hidden="true" />
      </Button>
      <Button
        type="button"
        variant="ghost-destructive"
        size="icon"
        aria-label={`Quitar resultado ${position}`}
        disabled={disabled}
        onClick={() => onRequestRemoval(index, text)}
      >
        <X aria-hidden="true" />
      </Button>
    </li>
  );
}

function RemoveOutcomeDialog({ removal, onCancel, onConfirm }) {
  return (
    <ConfirmActionDialog
      open
      onOpenChange={(open) => {
        if (!open) onCancel();
      }}
      title={`¿Quitar el resultado ${removal.index + 1}?`}
      description={`Se pierde el texto «${removal.text}».`}
      confirmLabel="Quitar resultado"
      onConfirm={() => onConfirm(removal.index)}
    />
  );
}

export function OutcomesEditor({ form, disabled }) {
  const { fields, append, move, remove } = useFieldArray({ control: form.control, name: 'learningOutcomes', keyName: 'fieldKey' });
  const outcomes = useWatch({ control: form.control, name: 'learningOutcomes' });
  const [pendingRemoval, setPendingRemoval] = useState(null);

  function requestRemoval(index, text) {
    if ((text ?? '').trim().length > 0) {
      setPendingRemoval({ index, text });
      return;
    }
    remove(index);
  }

  function confirmRemoval(index) {
    remove(index);
    setPendingRemoval(null);
  }

  return (
    <div className="flex flex-col gap-3">
      <ol className="flex flex-col gap-2">
        {fields.map((field, index) => (
          <OutcomeRow
            key={field.fieldKey}
            form={form}
            index={index}
            count={fields.length}
            text={outcomes?.[index]?.text ?? ''}
            disabled={disabled}
            onMove={move}
            onRequestRemoval={requestRemoval}
          />
        ))}
      </ol>
      <div>
        <Button type="button" variant="outline" size="sm" disabled={disabled} onClick={() => append(EMPTY_OUTCOME)}>
          Agregar resultado
        </Button>
      </div>
      {pendingRemoval && (
        <RemoveOutcomeDialog
          removal={pendingRemoval}
          onCancel={() => setPendingRemoval(null)}
          onConfirm={confirmRemoval}
        />
      )}
    </div>
  );
}
