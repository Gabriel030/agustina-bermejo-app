import { useState } from 'react';
import { Notice } from '@/components/Notice';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { Sheet, SheetContent, SheetDescription, SheetFooter, SheetHeader, SheetTitle } from '@/components/ui/sheet';
import { EvaluationFields } from '@/features/evaluation/components/EvaluationFields';
import {
  defaultEvaluation,
  evaluationFromScheme,
  evaluationSchemeName,
  evaluationSchemePayload,
  isEvaluationValid,
} from '@/features/evaluation/evaluationRegime';
import { useCrearEsquema, useEditarEsquema } from '@/features/evaluation/hooks/useEvaluationConfig';
import { SCHEME_SHEET_MODE } from '@/features/evaluation/lib/schemeSheet';

const SCHEME_ERROR_MESSAGES = {
  INVALID_EVALUATION_SCHEME: 'El esquema tiene notas fuera de 1 a 10 o una nota de promoción menor que la de aprobación.',
  EVALUATION_SCHEME_IN_USE: 'Ese esquema ya está asignado a alguna materia o comisión y no se puede editar: creá uno nuevo.',
};

function initialValues(target) {
  if (target.mode === SCHEME_SHEET_MODE.EDIT) return { name: target.scheme.name, evaluation: evaluationFromScheme(target.scheme) };
  if (target.mode === SCHEME_SHEET_MODE.DUPLICATE) {
    return { name: `${target.scheme.name} (copia)`, evaluation: evaluationFromScheme(target.scheme) };
  }
  return { name: '', evaluation: defaultEvaluation() };
}

function SchemeForm({ target, schemes, onClose }) {
  const editing = target.mode === SCHEME_SHEET_MODE.EDIT;
  const [name, setName] = useState(() => initialValues(target).name);
  const [evaluation, setEvaluation] = useState(() => initialValues(target).evaluation);
  const [error, setError] = useState(null);
  const createScheme = useCrearEsquema();
  const editScheme = useEditarEsquema();
  const saving = createScheme.isPending || editScheme.isPending;

  async function save() {
    setError(null);
    const payload = {
      ...evaluationSchemePayload(evaluation),
      name: name.trim() || evaluationSchemeName(evaluation),
      finalWeight: editing ? (target.scheme.finalWeight ?? null) : null,
      aggregationMethod: editing ? (target.scheme.aggregationMethod ?? 'SIMPLE_AVERAGE') : 'SIMPLE_AVERAGE',
      notes: editing ? (target.scheme.notes ?? null) : null,
    };
    try {
      if (editing) {
        await editScheme.mutateAsync({ id: target.scheme.id, payload });
      } else {
        await createScheme.mutateAsync(payload);
      }
      onClose();
    } catch (failure) {
      setError(SCHEME_ERROR_MESSAGES[failure.code] ?? failure.message);
    }
  }

  return (
    <>
      <SheetHeader>
        <SheetTitle>{editing ? 'Editar esquema' : 'Nuevo esquema'}</SheetTitle>
        <SheetDescription>
          {target.mode === SCHEME_SHEET_MODE.DUPLICATE ? `Copia de ${target.scheme.name}.` : 'Mínimos, promoción y régimen de evaluación.'}
        </SheetDescription>
      </SheetHeader>
      <div className="flex flex-1 flex-col gap-4 overflow-y-auto px-4 pb-4">
        <div className="flex flex-col gap-1.5">
          <Label htmlFor="scheme-name">Nombre (opcional)</Label>
          <Input id="scheme-name" value={name} onChange={(event) => setName(event.target.value)} placeholder={evaluationSchemeName(evaluation)} />
        </div>
        <EvaluationFields value={evaluation} onChange={setEvaluation} schemes={schemes} idPrefix="esquema" />
        {error && (
          <Notice tone="danger" role="alert" className="font-semibold">
            {error}
          </Notice>
        )}
      </div>
      <SheetFooter className="flex-row justify-end border-t border-border">
        <Button type="button" variant="outline" onClick={onClose} disabled={saving} className="min-h-11 md:min-h-8">
          Cancelar
        </Button>
        <Button type="button" variant="primary" onClick={save} loading={saving} disabled={saving || !isEvaluationValid(evaluation)} className="min-h-11 md:min-h-8">
          {editing ? 'Guardar cambios' : 'Crear esquema'}
        </Button>
      </SheetFooter>
    </>
  );
}

export function EvaluationSchemeSheet({ target, schemes, onClose }) {
  return (
    <Sheet open={Boolean(target)} onOpenChange={(open) => !open && onClose()}>
      <SheetContent className="w-full gap-0 p-0 sm:max-w-md">
        {target && <SchemeForm key={`${target.mode}-${target.scheme?.id ?? 'new'}`} target={target} schemes={schemes} onClose={onClose} />}
      </SheetContent>
    </Sheet>
  );
}
