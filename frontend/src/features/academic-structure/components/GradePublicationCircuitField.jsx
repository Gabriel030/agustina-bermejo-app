import { useState } from 'react';
import { describeError } from '@/api/describeError';
import { ChangesTable } from '@/components/ChangesTable';
import ConfirmActionDialog from '@/components/ConfirmActionDialog';
import { Button } from '@/components/ui/button';
import { Label } from '@/components/ui/label';
import { RadioGroup, RadioGroupItem } from '@/components/ui/radio-group';
import { toast } from '@/components/ui/toast-store';
import { useChangeGradePublicationCircuit } from '../hooks/useSubjects';
import { CIRCUIT_OPTIONS, circuitLabel } from '../lib/gradePublicationCircuit';
import { FieldError } from '@/components/FieldError';

export function GradePublicationCircuitField({ subjectId, initial, kind = 'subjects', idPrefix = 'subject-circuit' }) {
  const changeCircuit = useChangeGradePublicationCircuit(kind);
  const [saved, setSaved] = useState(initial);
  const [selected, setSelected] = useState(initial);
  const [reviewing, setReviewing] = useState(false);
  const [error, setError] = useState(null);
  const unchanged = selected === saved;

  function confirm() {
    changeCircuit.mutate(
      { id: subjectId, gradePublicationCircuit: selected },
      {
        onSuccess: () => {
          setSaved(selected);
          setReviewing(false);
          setError(null);
          toast.success('Cambios guardados');
        },
        onError: (failure) => setError(describeError(failure).message),
      },
    );
  }

  return (
    <div className="flex flex-col gap-3 border-t border-neutral-bg pt-5">
      <h3 id={`${idPrefix}-label`} className="text-size-14 font-semibold text-ink">
        Cómo se publican las notas
      </h3>
      <RadioGroup value={selected} onValueChange={setSelected} aria-labelledby={`${idPrefix}-label`} className="grid gap-2 md:grid-cols-2">
        {CIRCUIT_OPTIONS.map((option) => (
          <Label
            key={option.value}
            htmlFor={`${idPrefix}-${option.value}`}
            className="flex min-h-11 cursor-pointer items-start gap-3 rounded-card border border-border px-3 py-3 has-data-[state=checked]:border-primary has-data-[state=checked]:bg-accent-soft"
          >
            <RadioGroupItem id={`${idPrefix}-${option.value}`} value={option.value} className="mt-0.5" />
            <span className="flex flex-col gap-0.5">
              <span className="text-size-14 font-semibold text-ink">{option.label}</span>
              <span className="text-size-12-5 font-normal text-ink-faint">{option.flow}</span>
            </span>
          </Label>
        ))}
      </RadioGroup>
      <div className="flex justify-end gap-2">
        <Button type="button" variant="outline" disabled={unchanged} onClick={() => setSelected(saved)} className="min-h-11 md:min-h-8">
          Cancelar
        </Button>
        <Button type="button" variant="primary" disabled={unchanged} onClick={() => setReviewing(true)} className="min-h-11 md:min-h-8">
          Revisar cambios
        </Button>
      </div>
      <ConfirmActionDialog
        open={reviewing}
        onOpenChange={(open) => {
          if (!open) {
            setReviewing(false);
            setError(null);
          }
        }}
        title="Confirmar cambios"
        description="Lo ya publicado no cambia. Las evaluaciones pendientes siguen su circuito."
        confirmLabel="Confirmar"
        confirmVariant="primary"
        cancelLabel="Volver"
        pending={changeCircuit.isPending}
        onConfirm={confirm}
      >
        <ChangesTable rows={[{ key: 'circuit', label: 'Publicación', today: circuitLabel(saved), next: circuitLabel(selected), difference: 'Cambia' }]} />
        {error && (
          <FieldError>
            {error}
          </FieldError>
        )}
      </ConfirmActionDialog>
    </div>
  );
}
