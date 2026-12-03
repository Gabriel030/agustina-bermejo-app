import { useState } from 'react';
import { toast } from 'sonner';
import { describeMutationFailure } from '@/api/mutationErrorPolicy';
import { StatusPill } from '@/components/StatusPill';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { NativeSelect } from '@/components/ui/native-select';
import { FormField } from '@/features/academic-structure/components/FormField';
import { PlanFailureNotice } from '@/features/academic-structure/components/plan-versions/PlanFailureNotice';
import { PlanVersionDialogShell } from '@/features/academic-structure/components/plan-versions/PlanVersionDialogShell';
import { useCreateCurriculumPlan, useCurriculumPlanSubjects } from '@/features/academic-structure/hooks/useCurriculumPlans';
import { classifyPlanFailure, derivePlanStatus, planLabel } from '@/features/academic-structure/lib/curriculumPlans';

const ACTION_BUTTON = 'min-h-11 md:min-h-8';

export function CreatePlanVersionDialog({ programId, plans, today, initialSourceId, onClose, onRefresh }) {
  const createPlan = useCreateCurriculumPlan(programId);
  const [name, setName] = useState('');
  const [validFrom, setValidFrom] = useState('');
  const [sourceId, setSourceId] = useState(initialSourceId ? String(initialSourceId) : '');
  const [touched, setTouched] = useState(false);
  const [failure, setFailure] = useState(null);
  const sourceSubjects = useCurriculumPlanSubjects(sourceId ? Number(sourceId) : null);
  const source = plans.find((plan) => String(plan.id) === sourceId);
  const nameError = touched && !name.trim() ? 'Poné un nombre para la versión.' : null;
  const validFromError = touched && !validFrom ? 'Indicá desde cuándo rige.' : null;

  async function submit() {
    setTouched(true);
    if (!name.trim() || !validFrom) return;
    setFailure(null);
    const body = { name: name.trim(), validFrom };
    if (sourceId) body.copyFromPlanId = Number(sourceId);
    try {
      await createPlan.mutateAsync(body);
      toast.success('Se creó el borrador. Cargale las materias desde «Plan de estudios».');
      onClose();
    } catch (error) {
      setFailure(classifyPlanFailure(error, describeMutationFailure(error)));
    }
  }

  const footer = (
    <>
      <Button type="button" variant="outline" className={ACTION_BUTTON} disabled={createPlan.isPending} onClick={onClose}>
        Cancelar
      </Button>
      <Button type="button" variant="primary" className={ACTION_BUTTON} loading={createPlan.isPending} onClick={submit}>
        Crear borrador
      </Button>
    </>
  );

  return (
    <PlanVersionDialogShell title="Crear versión" description="Se crea como borrador: no cambia nada hasta que la actives." busy={createPlan.isPending} onClose={onClose} footer={footer}>
      <FormField id="plan-version-name" label="Nombre" required error={nameError}>
        <Input
          id="plan-version-name"
          value={name}
          onChange={(event) => setName(event.target.value)}
          aria-invalid={nameError ? 'true' : undefined}
          aria-describedby={nameError ? 'plan-version-name-error' : undefined}
          autoComplete="off"
        />
      </FormField>
      <FormField id="plan-version-valid-from" label="Inicio de vigencia" required error={validFromError} hint="Las cohortes que empiecen desde esta fecha toman esta versión.">
        <Input
          id="plan-version-valid-from"
          type="date"
          value={validFrom}
          onChange={(event) => setValidFrom(event.target.value)}
          aria-invalid={validFromError ? 'true' : undefined}
          aria-describedby={validFromError ? 'plan-version-valid-from-error' : undefined}
        />
      </FormField>
      <FormField id="plan-version-copy-from" label="Copiar de">
        <NativeSelect id="plan-version-copy-from" value={sourceId} onChange={(event) => setSourceId(event.target.value)}>
          {plans.map((plan) => (
            <option key={plan.id} value={plan.id}>
              {`${planLabel(plan)} (${derivePlanStatus(plan, today).label})`}
            </option>
          ))}
          <option value="">Sin copiar (en blanco)</option>
        </NativeSelect>
      </FormField>
      <div className="flex flex-wrap gap-2" aria-live="polite">
        {source ? (
          <>
            <StatusPill>{sourceSubjects.data ? `${sourceSubjects.data.length} materias` : 'Contando materias'}</StatusPill>
            <StatusPill>{`Se copian desde v${source.versionNumber}`}</StatusPill>
          </>
        ) : (
          <StatusPill>0 materias</StatusPill>
        )}
      </div>
      <PlanFailureNotice failure={failure} onRefresh={onRefresh} />
    </PlanVersionDialogShell>
  );
}
